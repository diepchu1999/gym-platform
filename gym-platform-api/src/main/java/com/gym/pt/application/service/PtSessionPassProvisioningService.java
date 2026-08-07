package com.gym.pt.application.service;

import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.api.PtSessionPassDirectory;
import com.gym.pt.api.PtSessionPassProvisioning;
import com.gym.pt.api.PtSessionPassRef;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

@Service
class PtSessionPassProvisioningService
        implements PtSessionPassProvisioning, PtSessionPassDirectory {
    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final OutboxRecorder outboxRecorder;

    PtSessionPassProvisioningService(
            ReadPtPort readPort,
            WritePtPort writePort,
            OutboxRecorder outboxRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.outboxRecorder = outboxRecorder;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public PtSessionPassRef activatePaidOrder(
            long memberId,
            long packagePlanId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
        requireValidRequest(
                memberId,
                packagePlanId,
                totalSessions,
                validFrom,
                validTo,
                sourceOrderId
        );
        ReadPtPort.PackagePlanTierSource mapping = readPort
                .findPackagePlanTier(packagePlanId)
                .orElseThrow(() -> DomainException.conflict(
                        "PT package plan tier mapping is missing during activation"
                ));
        Optional<WritePtPort.InsertedPtSessionPass> inserted =
                writePort.insertPaidSessionPass(new WritePtPort.NewPaidPtSessionPass(
                        memberId,
                        mapping.trainerTierId(),
                        totalSessions,
                        validFrom,
                        validTo,
                        sourceOrderId
                ));
        if (inserted.isEmpty()) {
            return requireMatchingReplay(
                    memberId,
                    mapping.trainerTierId(),
                    totalSessions,
                    validFrom,
                    validTo,
                    sourceOrderId
            );
        }

        PtSessionPassRef created = new PtSessionPassRef(
                inserted.get().id(),
                inserted.get().code(),
                memberId,
                mapping.trainerTierId(),
                mapping.trainerTierCode(),
                totalSessions,
                totalSessions,
                validFrom,
                validTo,
                "ACTIVE",
                sourceOrderId
        );
        outboxRecorder.record(
                "pt_session_pass",
                created.id(),
                "PtSessionPassActivated",
                Map.of(
                        "eventVersion", 1,
                        "ptSessionPassCode", created.code(),
                        "trainerTierCode", created.trainerTierCode(),
                        "totalSessions", created.totalSessions(),
                        "validFrom", created.validFrom().toString(),
                        "validTo", created.validTo().toString()
                )
        );
        return created;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PtSessionPassRef> findBySourceOrderId(long sourceOrderId) {
        if (sourceOrderId <= 0) {
            return Optional.empty();
        }
        return readPort.findSessionPassBySourceOrderId(sourceOrderId)
                .map(PtSessionPassProvisioningService::toRef);
    }

    private PtSessionPassRef requireMatchingReplay(
            long memberId,
            long trainerTierId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
        PtSessionPassRef existing = findBySourceOrderId(sourceOrderId)
                .orElseThrow(() -> DomainException.conflict(
                        "PT session pass provisioning is still in progress; please retry"
                ));
        boolean matching = existing.memberId() == memberId
                && existing.trainerTierId() == trainerTierId
                && existing.totalSessions() == totalSessions
                && existing.validFrom().isEqual(validFrom)
                && existing.validTo().isEqual(validTo);
        if (!matching) {
            throw DomainException.conflict(
                    "Source order has already provisioned a different PT session pass"
            );
        }
        return existing;
    }

    private static void requireValidRequest(
            long memberId,
            long packagePlanId,
            int totalSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            long sourceOrderId
    ) {
        if (memberId <= 0) {
            throw DomainException.validation("memberId must be > 0");
        }
        if (packagePlanId <= 0) {
            throw DomainException.validation("packagePlanId must be > 0");
        }
        if (totalSessions <= 0) {
            throw DomainException.validation("totalSessions must be > 0");
        }
        if (validFrom == null || validTo == null || !validTo.isAfter(validFrom)) {
            throw DomainException.validation("PT session pass validity period is invalid");
        }
        if (sourceOrderId <= 0) {
            throw DomainException.validation("sourceOrderId must be > 0");
        }
    }

    private static PtSessionPassRef toRef(
            ReadPtPort.PtSessionPassProvisioningSource source
    ) {
        return new PtSessionPassRef(
                source.id(),
                source.code(),
                source.memberId(),
                source.trainerTierId(),
                source.trainerTierCode(),
                source.totalSessions(),
                source.remainingSessions(),
                source.validFrom(),
                source.validTo(),
                source.status(),
                source.sourceOrderId()
        );
    }
}
