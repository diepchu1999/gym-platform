package com.gym.messaging.application.service;

import com.gym.audit.api.AuditActor;
import com.gym.audit.api.AuditEntity;
import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.messaging.application.port.in.QueryOutboxEventUseCase;
import com.gym.messaging.application.port.in.RetryOutboxEventUseCase;
import com.gym.messaging.application.port.out.ReadOutboxEventPort;
import com.gym.messaging.application.port.out.RetryOutboxEventPort;
import com.gym.messaging.application.query.SearchOutboxEventsQuery;
import com.gym.messaging.application.view.OutboxEventDetail;
import com.gym.messaging.application.view.OutboxRelaySummary;
import com.gym.messaging.domain.OutboxEventStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
class OutboxOperationsService implements QueryOutboxEventUseCase, RetryOutboxEventUseCase {
    private final ReadOutboxEventPort readPort;
    private final RetryOutboxEventPort retryPort;
    private final BranchAuthorizationService authorizationService;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    OutboxOperationsService(
            ReadOutboxEventPort readPort,
            RetryOutboxEventPort retryPort,
            BranchAuthorizationService authorizationService,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.retryPort = retryPort;
        this.authorizationService = authorizationService;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public OutboxRelaySummary summary(String keycloakUserId) {
        authorizationService.requireGlobalPermission(keycloakUserId, SecurityPermission.OUTBOX_VIEW);
        ReadOutboxEventPort.RelaySummarySource source = readPort.summary(OffsetDateTime.now(clock));
        return new OutboxRelaySummary(
                source.pendingCount(), source.dueCount(), source.failedCount(),
                source.publishedCount(), source.oldestPendingAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public OutboxEventDetail get(UUID eventId, String keycloakUserId) {
        authorizationService.requireGlobalPermission(keycloakUserId, SecurityPermission.OUTBOX_VIEW);
        return toDetail(requireEvent(eventId));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<OutboxEventDetail> search(SearchOutboxEventsQuery query) {
        authorizationService.requireGlobalPermission(
                query.keycloakUserId(), SecurityPermission.OUTBOX_VIEW
        );
        return readPort.search(new ReadOutboxEventPort.SearchCriteria(
                query.status(), query.aggregateType(), query.eventType(),
                query.occurredFrom(), query.occurredTo(),
                query.pageIndex(), query.size()
        )).map(OutboxOperationsService::toDetail);
    }

    @Override
    @Transactional
    public OutboxEventDetail retry(UUID eventId, String keycloakUserId) {
        StaffPrincipalRef principal = authorizationService.requireGlobalPermission(
                keycloakUserId, SecurityPermission.OUTBOX_RETRY
        );
        ReadOutboxEventPort.OutboxEventSource before = requireEvent(eventId);
        if (retryPort.retryFailed(eventId, OffsetDateTime.now(clock)) != 1) {
            throw DomainException.conflict(
                    "Only FAILED outbox events can be retried: " + eventId
            );
        }
        ReadOutboxEventPort.OutboxEventSource after = requireEvent(eventId);
        auditRecorder.record(new AuditRecord(
                AuditActor.staff(principal.id(), principal.employeeCode()),
                "OUTBOX_EVENT_RETRY_REQUESTED",
                AuditEntity.global("OUTBOX_EVENT", before.id(), before.eventId().toString()),
                new RetryAuditSnapshot(before.status(), before.retryCount()),
                new RetryAuditSnapshot(after.status(), after.retryCount())
        ));
        return toDetail(after);
    }

    private ReadOutboxEventPort.OutboxEventSource requireEvent(UUID eventId) {
        if (eventId == null) {
            throw DomainException.validation("eventId is required");
        }
        return readPort.findByEventId(eventId)
                .orElseThrow(() -> DomainException.notFound(
                        "Outbox event not found: " + eventId
                ));
    }

    private static OutboxEventDetail toDetail(ReadOutboxEventPort.OutboxEventSource source) {
        return new OutboxEventDetail(
                source.eventId(), source.aggregateType(), source.eventType(),
                source.eventVersion(), source.status(), source.occurredAt(),
                source.publishedAt(), source.retryCount(), source.nextAttemptAt(),
                source.lastAttemptAt(), source.failedAt(), source.lastError(), source.createdAt()
        );
    }

    private record RetryAuditSnapshot(OutboxEventStatus status, int retryCount) {
    }
}
