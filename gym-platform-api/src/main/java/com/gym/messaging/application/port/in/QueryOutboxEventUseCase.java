package com.gym.messaging.application.port.in;

import com.gym.messaging.application.query.SearchOutboxEventsQuery;
import com.gym.messaging.application.view.OutboxEventDetail;
import com.gym.messaging.application.view.OutboxRelaySummary;
import com.gym.shared.api.PageResponse;

import java.util.UUID;

public interface QueryOutboxEventUseCase {
    OutboxRelaySummary summary(String keycloakUserId);

    OutboxEventDetail get(UUID eventId, String keycloakUserId);

    PageResponse<OutboxEventDetail> search(SearchOutboxEventsQuery query);
}
