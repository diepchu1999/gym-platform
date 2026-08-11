package com.gym.audit.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record SearchAuditLogsQuery(
        String branchCode,
        String action,
        String entityType,
        String entityCode,
        String actorCode,
        OffsetDateTime from,
        OffsetDateTime to,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public SearchAuditLogsQuery {
        if (from != null && to != null && from.isAfter(to)) {
            throw DomainException.validation("from must not be after to");
        }
    }

    public static SearchAuditLogsQuery from(
            String branchCode,
            String action,
            String entityType,
            String entityCode,
            String actorCode,
            OffsetDateTime from,
            OffsetDateTime to,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchAuditLogsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(action),
                QueryParams.filterOrNull(entityType),
                QueryParams.filterOrNull(entityCode),
                QueryParams.filterOrNull(actorCode),
                from,
                to,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
