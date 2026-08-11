package com.gym.messaging.application.consumer;

import com.gym.messaging.application.dispatch.OutboxEventConsumer;
import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationRecorder;
import com.gym.notification.api.NotificationRequest;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
class MembershipActivatedNotificationConsumer implements OutboxEventConsumer {
    private static final String EVENT_TYPE = "MembershipActivated";
    private static final String CONSUMER_NAME = "notification.membership-activated.v1";

    private final OutboxEventContractDecoder decoder;
    private final OutboxEventReferenceResolver references;
    private final NotificationRecorder notificationRecorder;

    MembershipActivatedNotificationConsumer(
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
        return CONSUMER_NAME;
    }

    @Override
    public boolean supports(OutboxEventEnvelope event) {
        return EVENT_TYPE.equals(event.eventType());
    }

    @Override
    public void handle(OutboxEventEnvelope event) {
        MembershipActivatedEventV1 payload = decoder.decode(
                event, MembershipActivatedEventV1.class
        );
        OutboxEventReferenceResolver.ResolvedReferences resolved = references.byCodes(
                event.eventType(), payload.saleBranchCode(), payload.memberCode()
        );
        notificationRecorder.enqueue(new NotificationRequest(
                resolved.branch().code(),
                resolved.member().code(),
                NotificationChannel.SMS,
                "MEMBERSHIP_ACTIVATED",
                Map.of(
                        "membershipCode", payload.membershipCode(),
                        "memberCode", payload.memberCode(),
                        "packagePlanCode", payload.packagePlanCode(),
                        "contractCode", payload.contractCode(),
                        "saleBranchCode", payload.saleBranchCode(),
                        "effectiveFrom", payload.effectiveFrom().toString(),
                        "effectiveTo", payload.effectiveTo().toString()
                ),
                null
        ));
    }
}
