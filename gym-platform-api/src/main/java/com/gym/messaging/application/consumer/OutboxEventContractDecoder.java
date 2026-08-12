package com.gym.messaging.application.consumer;

import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.dispatch.PermanentOutboxDispatchException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
class OutboxEventContractDecoder {
    private final ObjectMapper objectMapper;

    OutboxEventContractDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    <T> T decode(OutboxEventEnvelope event, Class<T> contractType) {
        if (event.eventVersion() != 1) {
            throw new PermanentOutboxDispatchException(
                    "Unsupported " + event.eventType() + " eventVersion: " + event.eventVersion()
            );
        }
        try {
            T decoded = objectMapper.treeToValue(event.payload(), contractType);
            if (decoded == null) {
                throw invalidPayload(event, null);
            }
            return decoded;
        } catch (JacksonException | IllegalArgumentException exception) {
            throw invalidPayload(event, exception);
        }
    }

    private static PermanentOutboxDispatchException invalidPayload(
            OutboxEventEnvelope event,
            Throwable cause
    ) {
        String message = "Invalid " + event.eventType() + " v1 payload";
        return cause == null
                ? new PermanentOutboxDispatchException(message)
                : new PermanentOutboxDispatchException(message, cause);
    }
}
