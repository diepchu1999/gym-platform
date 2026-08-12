package com.gym.messaging.application.dispatch;

public interface OutboxEventConsumer {
    String consumerName();

    boolean supports(OutboxEventEnvelope event);

    void handle(OutboxEventEnvelope event);
}
