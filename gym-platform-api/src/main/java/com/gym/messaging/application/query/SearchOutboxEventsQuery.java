package com.gym.messaging.application.query;

import com.gym.messaging.domain.OutboxEventStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record SearchOutboxEventsQuery(
        OutboxEventStatus status,
        String aggregateType,
        String eventType,
        OffsetDateTime occurredFrom,
        OffsetDateTime occurredTo,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchOutboxEventsQuery from(
            String status,
            String aggregateType,
            String eventType,
            OffsetDateTime occurredFrom,
            OffsetDateTime occurredTo,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        if (occurredFrom != null && occurredTo != null && occurredTo.isBefore(occurredFrom)) {
            throw DomainException.validation("occurredTo must be >= occurredFrom");
        }
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchOutboxEventsQuery(
                Enums.parseStrict(OutboxEventStatus.class, "status", status),
                QueryParams.filterOrNull(aggregateType),
                QueryParams.filterOrNull(eventType),
                occurredFrom,
                occurredTo,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
