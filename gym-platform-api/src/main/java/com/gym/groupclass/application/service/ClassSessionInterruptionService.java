package com.gym.groupclass.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.booking.api.BookingInterruptionRecovery;
import com.gym.booking.api.GroupBookingInterruption;
import com.gym.booking.api.GroupBookingInterruptionRequest;
import com.gym.booking.api.GroupBookingInterruptionResult;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.api.GroupClassIncidentDirectory;
import com.gym.groupclass.api.GroupClassIncidentRef;
import com.gym.groupclass.application.command.InterruptClassSessionCommand;
import com.gym.groupclass.application.port.in.InterruptClassSessionUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.port.out.WriteGroupClassPort;
import com.gym.groupclass.application.view.ClassSessionIncidentDetail;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
class ClassSessionInterruptionService implements InterruptClassSessionUseCase,
        GroupClassIncidentDirectory {
    private static final String BOOKING_TYPE = "GROUP_CLASS";
    private static final Set<String> REASONS = Set.of(
            "STAFF_NEGLIGENCE_SERIOUS_INJURY",
            "FACILITY_INCIDENT"
    );

    private final ReadGroupClassPort readPort;
    private final WriteGroupClassPort writePort;
    private final GroupBookingInterruption bookingInterruption;
    private final BookingInterruptionRecovery bookingRecovery;
    private final ClassBookingCancellationService cancellationService;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    ClassSessionInterruptionService(
            ReadGroupClassPort readPort,
            WriteGroupClassPort writePort,
            GroupBookingInterruption bookingInterruption,
            BookingInterruptionRecovery bookingRecovery,
            ClassBookingCancellationService cancellationService,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.bookingInterruption = bookingInterruption;
        this.bookingRecovery = bookingRecovery;
        this.cancellationService = cancellationService;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ClassSessionIncidentDetail handle(InterruptClassSessionCommand command) {
        requireReason(command.reason());
        ReadGroupClassPort.ClassSessionSource session = readPort.lockSessionByCode(
                        command.sessionCode()
                )
                .orElseThrow(() -> DomainException.notFound(
                        "Class session not found: " + command.sessionCode()
                ));
        BranchRef branch = branchDirectory.findRefById(session.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Class session branch no longer exists: " + session.code()
                ));
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.CLASS_SESSION_INTERRUPT
        );
        OffsetDateTime occurredAt = OffsetDateTime.now(clock);
        var inserted = writePort.insertIncident(new WriteGroupClassPort.NewClassIncident(
                session.id(),
                session.branchId(),
                command.reason(),
                actor.id(),
                occurredAt
        ));
        if (inserted.isEmpty()) {
            GroupClassIncidentRef existing = readPort.findIncidentBySessionId(session.id())
                    .orElseThrow(() -> DomainException.conflict(
                            "Class-session incident conflict could not be resolved"
                    ));
            if (!existing.reason().equals(command.reason())) {
                throw DomainException.conflict(
                        "Class session " + session.code()
                                + " was already interrupted as " + existing.reason()
                );
            }
            int affected = bookingRecovery.findByGroupIncidentCode(existing.incidentCode()).size();
            return detail(existing, affected, 0, true);
        }
        if (!"ONGOING".equals(session.status().name())) {
            throw DomainException.conflict(
                    "Class session must be ONGOING before recording an interruption (status="
                            + session.status() + ")"
            );
        }
        GroupClassIncidentRef incident = readPort.findIncidentByCode(inserted.get().code())
                .orElseThrow(() -> DomainException.conflict(
                        "Class-session incident could not be reloaded"
                ));
        List<ReadGroupClassPort.ClassBookingSource> classBookings =
                readPort.listClassBookingsBySessionId(session.id());
        GroupBookingInterruptionResult result = classBookings.isEmpty()
                ? new GroupBookingInterruptionResult(List.of(), 0)
                : bookingInterruption.interrupt(new GroupBookingInterruptionRequest(
                        classBookings.stream()
                                .map(ReadGroupClassPort.ClassBookingSource::bookingId)
                                .toList(),
                        BOOKING_TYPE,
                        incident.incidentCode(),
                        command.reason(),
                        actor.id()
                ));
        Set<Long> interruptedIds = result.interruptions().stream()
                .map(com.gym.booking.api.BookingInterruptionRef::bookingId)
                .collect(Collectors.toSet());
        int cancelled = cancellationService.cancelUnarrivedAfterIncident(
                session,
                actor,
                interruptedIds
        );
        if (writePort.abortSession(session.code()) != 1) {
            throw DomainException.conflict(
                    "Class session was concurrently modified: " + session.code()
            );
        }
        auditRecorder.record(AuditRecord.staffAction(
                actor,
                "CLASS_SESSION_INTERRUPTED",
                "class_session_incident",
                incident.id(),
                incident.incidentCode(),
                session.branchId(),
                Map.of("classSessionCode", session.code(), "status", "ONGOING"),
                Map.of(
                        "classSessionCode", session.code(),
                        "status", "ABORTED",
                        "reason", incident.reason(),
                        "affectedBookings", result.interruptions().size()
                )
        ));
        outboxRecorder.record(
                "class_session_incident",
                incident.id(),
                "ClassSessionInterrupted",
                Map.of(
                        "eventVersion", 1,
                        "incidentCode", incident.incidentCode(),
                        "classSessionCode", session.code(),
                        "branchCode", branch.code(),
                        "reason", incident.reason(),
                        "affectedBookings", result.interruptions().size(),
                        "occurredAt", occurredAt.toString()
                )
        );
        return detail(incident, result.interruptions().size(), cancelled, false);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Optional<GroupClassIncidentRef> findByCode(String incidentCode) {
        return readPort.findIncidentByCode(incidentCode);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupClassIncidentRef> findByCodes(Collection<String> incidentCodes) {
        return readPort.findIncidentsByCodes(incidentCodes);
    }

    private static ClassSessionIncidentDetail detail(
            GroupClassIncidentRef incident,
            int affected,
            int cancelled,
            boolean replayed
    ) {
        return new ClassSessionIncidentDetail(
                incident.incidentCode(),
                incident.classSessionCode(),
                incident.reason(),
                affected,
                cancelled,
                replayed,
                incident.occurredAt()
        );
    }

    private static void requireReason(String reason) {
        if (!REASONS.contains(reason)) {
            throw DomainException.validation(
                    "Group-class interruptions support reasons: "
                            + String.join(", ", REASONS)
            );
        }
    }
}
