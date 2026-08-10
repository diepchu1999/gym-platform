package com.gym.groupclass.application.service;

import com.gym.groupclass.api.ClassPassDirectory;
import com.gym.groupclass.api.ClassPassProvisioning;
import com.gym.groupclass.api.ClassPassRef;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

@Service
class ClassPassProvisioningService implements ClassPassProvisioning, ClassPassDirectory {
    private final ReadGroupClassPort readPort;
    private final WriteGroupClassPort writePort;
    private final OutboxRecorder outboxRecorder;

    ClassPassProvisioningService(
            ReadGroupClassPort readPort,
            WriteGroupClassPort writePort,
            OutboxRecorder outboxRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.outboxRecorder = outboxRecorder;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public ClassPassRef activatePaidOrder(
            long memberId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
        requireValidRequest(memberId, totalSessions, validFrom, validTo, sourceOrderId);
        Optional<WriteGroupClassPort.InsertedClassPass> inserted =
                writePort.insertPaidClassPass(new WriteGroupClassPort.NewPaidClassPass(
                        memberId,
                        totalSessions,
                        validFrom,
                        validTo,
                        sourceOrderId
                ));
        if (inserted.isEmpty()) {
            return requireMatchingReplay(
                    memberId,
                    totalSessions,
                    validFrom,
                    validTo,
                    sourceOrderId
            );
        }

        ClassPassRef created = new ClassPassRef(
                inserted.get().id(),
                inserted.get().code(),
                memberId,
                totalSessions,
                totalSessions,
                validFrom,
                validTo,
                "ACTIVE",
                sourceOrderId
        );
        outboxRecorder.record(
                "class_pass",
                created.id(),
                "ClassPassActivated",
                Map.of(
                        "eventVersion", 1,
                        "classPassCode", created.code(),
                        "totalSessions", created.totalSessions(),
                        "validFrom", created.validFrom().toString(),
                        "validTo", created.validTo().toString()
                )
        );
        return created;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClassPassRef> findBySourceOrderId(long sourceOrderId) {
        if (sourceOrderId <= 0) {
            return Optional.empty();
        }
        return readPort.findPassBySourceOrderId(sourceOrderId)
                .map(ClassPassProvisioningService::toRef);
    }

    private ClassPassRef requireMatchingReplay(
            long memberId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
        ClassPassRef existing = findBySourceOrderId(sourceOrderId)
                .orElseThrow(() -> DomainException.conflict(
                        "Class pass provisioning is still in progress; please retry"
                ));
        boolean matching = existing.memberId() == memberId
                && existing.totalSessions() == totalSessions
                && existing.validFrom().isEqual(validFrom)
                && existing.validTo().isEqual(validTo);
        if (!matching) {
            throw DomainException.conflict(
                    "Source order has already provisioned a different class pass"
            );
        }
        return existing;
    }

    private static void requireValidRequest(
            long memberId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
        if (memberId <= 0) {
            throw DomainException.validation("memberId must be > 0");
        }
        if (totalSessions <= 0) {
            throw DomainException.validation("totalSessions must be > 0");
        }
        if (validFrom == null || validTo == null || !validTo.isAfter(validFrom)) {
            throw DomainException.validation("Class pass validity period is invalid");
        }
        if (sourceOrderId <= 0) {
            throw DomainException.validation("sourceOrderId must be > 0");
        }
    }

    private static ClassPassRef toRef(
            ReadGroupClassPort.ClassPassProvisioningSource source
    ) {
        return new ClassPassRef(
                source.id(),
                source.code(),
                source.memberId(),
                source.totalSessions(),
                source.remainingSessions(),
                source.validFrom(),
                source.validTo(),
                source.status(),
                source.sourceOrderId()
        );
    }
}
