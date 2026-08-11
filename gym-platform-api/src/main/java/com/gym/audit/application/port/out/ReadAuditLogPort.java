package com.gym.audit.application.port.out;

import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;

public interface ReadAuditLogPort {
    PageResponse<AuditLogSource> search(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            String action,
            String entityType,
            String entityCode,
            String actorCode,
            OffsetDateTime from,
            OffsetDateTime to,
            int pageIndex,
            int size
    ) {
    }

    record AuditLogSource(
            String actorType,
            String actorCode,
            String action,
            String entityType,
            String entityCode,
            String beforeData,
            String afterData,
            String ipAddress,
            OffsetDateTime createdAt
    ) {
    }
}
