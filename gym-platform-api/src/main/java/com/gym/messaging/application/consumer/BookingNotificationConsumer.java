package com.gym.messaging.application.consumer;

import com.gym.messaging.application.dispatch.OutboxEventConsumer;
import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationRecorder;
import com.gym.notification.api.NotificationRequest;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
class BookingNotificationConsumer implements OutboxEventConsumer {
    private static final String CREATED = "BookingCreated";
    private static final String CANCELLED = "BookingCancellationRecorded";
    private static final String NO_SHOW = "BookingNoShowRecorded";
    private static final Set<String> SUPPORTED_TYPES = Set.of(CREATED, CANCELLED, NO_SHOW);

    private final OutboxEventContractDecoder decoder;
    private final OutboxEventReferenceResolver references;
    private final NotificationRecorder notificationRecorder;

    BookingNotificationConsumer(
            OutboxEventContractDecoder decoder,
            OutboxEventReferenceResolver references,
            NotificationRecorder notificationRecorder
    ) {
        this.decoder = decoder;
        this.references = references;
        this.notificationRecorder = notificationRecorder;
    }

    @Override
    public String consumerName() {
        return "notification.booking-lifecycle.v1";
    }

    @Override
    public boolean supports(OutboxEventEnvelope event) {
        return SUPPORTED_TYPES.contains(event.eventType());
    }

    @Override
    public void handle(OutboxEventEnvelope event) {
        switch (event.eventType()) {
            case CREATED -> enqueueCreated(event);
            case CANCELLED -> enqueueCancelled(event);
            case NO_SHOW -> enqueueNoShow(event);
            default -> throw new IllegalStateException(
                    "Unsupported booking notification event: " + event.eventType()
            );
        }
    }

    private void enqueueCreated(OutboxEventEnvelope event) {
        BookingCreatedEventV1 payload = decoder.decode(event, BookingCreatedEventV1.class);
        enqueue(
                event,
                payload.branchId(),
                payload.memberId(),
                "BOOKING_CREATED",
                Map.of(
                        "bookingCode", payload.bookingCode(),
                        "bookingType", payload.bookingType(),
                        "status", payload.status(),
                        "startTime", payload.startTime().toString(),
                        "endTime", payload.endTime().toString(),
                        "createdAt", payload.createdAt().toString()
                )
        );
    }

    private void enqueueCancelled(OutboxEventEnvelope event) {
        BookingCancellationRecordedEventV1 payload = decoder.decode(
                event, BookingCancellationRecordedEventV1.class
        );
        enqueue(
                event,
                payload.branchId(),
                payload.memberId(),
                "BOOKING_CANCELLED",
                Map.of(
                        "bookingCode", payload.bookingCode(),
                        "bookingType", payload.bookingType(),
                        "startTime", payload.startTime().toString(),
                        "endTime", payload.endTime().toString(),
                        "cancelledBy", payload.cancelledBy(),
                        "reason", payload.reason(),
                        "cancelledAt", payload.cancelledAt().toString(),
                        "restorationEligible", payload.restorationEligible(),
                        "refundEligible", payload.refundEligible(),
                        "quotaRestorationEligible", payload.quotaRestorationEligible()
                )
        );
    }

    private void enqueueNoShow(OutboxEventEnvelope event) {
        BookingNoShowRecordedEventV1 payload = decoder.decode(
                event, BookingNoShowRecordedEventV1.class
        );
        enqueue(
                event,
                payload.branchId(),
                payload.memberId(),
                "BOOKING_NO_SHOW",
                Map.of(
                        "bookingCode", payload.bookingCode(),
                        "bookingType", payload.bookingType(),
                        "startTime", payload.startTime().toString(),
                        "endTime", payload.endTime().toString(),
                        "noShowAt", payload.noShowAt().toString()
                )
        );
    }

    private void enqueue(
            OutboxEventEnvelope event,
            long branchId,
            long memberId,
            String templateCode,
            Map<String, ?> payload
    ) {
        OutboxEventReferenceResolver.ResolvedReferences resolved = references.byIds(
                event.eventType(), branchId, memberId
        );
        notificationRecorder.enqueue(new NotificationRequest(
                resolved.branch().code(),
                resolved.member().code(),
                NotificationChannel.SMS,
                templateCode,
                payload,
                null
        ));
    }
}
