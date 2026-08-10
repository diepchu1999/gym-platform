package com.gym.groupclass.application.query;

import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record SearchClassSessionsQuery(
        String branchCode,
        String classTypeCode,
        ClassSessionStatus status,
        OffsetDateTime fromTime,
        OffsetDateTime toTime,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchClassSessionsQuery from(
            String branchCode,
            String classTypeCode,
            String status,
            String fromTime,
            String toTime,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        OffsetDateTime normalizedFrom = optionalDateTime(fromTime, "fromTime");
        OffsetDateTime normalizedTo = optionalDateTime(toTime, "toTime");
        if (normalizedFrom != null && normalizedTo != null
                && !normalizedTo.isAfter(normalizedFrom)) {
            throw DomainException.validation("toTime must be after fromTime");
        }
        return new SearchClassSessionsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(classTypeCode),
                Enums.parseStrict(
                        ClassSessionStatus.class,
                        "status",
                        QueryParams.filterOrNull(status)
                ),
                normalizedFrom,
                normalizedTo,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }

    private static OffsetDateTime optionalDateTime(String value, String field) {
        String normalized = QueryParams.filterOrNull(value);
        return normalized == null ? null : Validations.requireDateTime(normalized, field);
    }
}
