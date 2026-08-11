package com.gym.messaging.adapter.in.rest.admin;

import com.gym.messaging.adapter.in.rest.admin.response.OutboxEventResponse;
import com.gym.messaging.adapter.in.rest.admin.response.OutboxRelaySummaryResponse;
import com.gym.messaging.application.port.in.QueryOutboxEventUseCase;
import com.gym.messaging.application.port.in.RetryOutboxEventUseCase;
import com.gym.messaging.application.query.SearchOutboxEventsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/outbox-events")
class AdminOutboxEventController {
    private final QueryOutboxEventUseCase queryEvents;
    private final RetryOutboxEventUseCase retryEvents;

    AdminOutboxEventController(
            QueryOutboxEventUseCase queryEvents,
            RetryOutboxEventUseCase retryEvents
    ) {
        this.queryEvents = queryEvents;
        this.retryEvents = retryEvents;
    }

    @GetMapping("/summary")
    ApiResponse<OutboxRelaySummaryResponse> summary(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(
                "OUTBOX_SUMMARY_FETCHED",
                "Outbox relay summary fetched",
                OutboxRelaySummaryResponse.from(queryEvents.summary(jwt.getSubject()))
        );
    }

    @GetMapping("/{eventId}")
    ApiResponse<OutboxEventResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID eventId
    ) {
        return ApiResponse.success(
                "OUTBOX_EVENT_FETCHED",
                "Outbox event fetched",
                OutboxEventResponse.from(queryEvents.get(eventId, jwt.getSubject()))
        );
    }

    @GetMapping
    ApiResponse<PageResponse<OutboxEventResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String aggregateType,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) OffsetDateTime occurredFrom,
            @RequestParam(required = false) OffsetDateTime occurredTo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "OUTBOX_EVENTS_SEARCHED",
                "Outbox events fetched",
                queryEvents.search(SearchOutboxEventsQuery.from(
                        status, aggregateType, eventType, occurredFrom, occurredTo,
                        jwt.getSubject(), page, size
                )).map(OutboxEventResponse::from)
        );
    }

    @PostMapping("/{eventId}/retry")
    ApiResponse<OutboxEventResponse> retry(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID eventId
    ) {
        return ApiResponse.success(
                "OUTBOX_EVENT_RETRY_SCHEDULED",
                "Outbox event scheduled for retry",
                OutboxEventResponse.from(retryEvents.retry(eventId, jwt.getSubject()))
        );
    }
}
