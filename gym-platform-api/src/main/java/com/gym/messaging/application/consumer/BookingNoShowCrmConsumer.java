package com.gym.messaging.application.consumer;

import com.gym.crm.api.NoShowCareTaskRecorder;
import com.gym.crm.api.NoShowCareTaskRequest;
import com.gym.messaging.application.dispatch.OutboxEventConsumer;
import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.dispatch.PermanentOutboxDispatchException;
import org.springframework.stereotype.Component;

@Component
class BookingNoShowCrmConsumer implements OutboxEventConsumer {
    private static final String EVENT_TYPE = "BookingNoShowRecorded";

    private final OutboxEventContractDecoder decoder;
    private final OutboxEventReferenceResolver references;
    private final NoShowCareTaskRecorder careTaskRecorder;

    BookingNoShowCrmConsumer(
            OutboxEventContractDecoder decoder,
            OutboxEventReferenceResolver references,
            NoShowCareTaskRecorder careTaskRecorder
    ) {
        this.decoder = decoder;
        this.references = references;
        this.careTaskRecorder = careTaskRecorder;
    }

    @Override
    public String consumerName() {
        return "crm.booking-no-show.v1";
    }

    @Override
    public boolean supports(OutboxEventEnvelope event) {
        return EVENT_TYPE.equals(event.eventType());
    }

    @Override
    public void handle(OutboxEventEnvelope event) {
        if (event.aggregateId() <= 0) {
            throw new PermanentOutboxDispatchException(
                    "BookingNoShowRecorded requires a positive booking aggregateId"
            );
        }
        BookingNoShowRecordedEventV1 payload = decoder.decode(
                event, BookingNoShowRecordedEventV1.class
        );
        OutboxEventReferenceResolver.ResolvedReferences resolved = references.byIds(
                event.eventType(), payload.branchId(), payload.memberId()
        );
        careTaskRecorder.record(new NoShowCareTaskRequest(
                event.eventId(),
                event.aggregateId(),
                payload.bookingCode(),
                resolved.branch().id(),
                resolved.member().id(),
                payload.noShowAt()
        ));
    }
}
