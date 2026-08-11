package com.gym.messaging.application.port.in;

import com.gym.messaging.application.dispatch.OutboxEventEnvelope;

public interface DispatchOutboxEventUseCase {
    void dispatch(OutboxEventEnvelope event);
}
