package com.gym.messaging.application.dispatch;

public final class PermanentOutboxDispatchException extends RuntimeException {
    public PermanentOutboxDispatchException(String message) {
        super(message);
    }

    public PermanentOutboxDispatchException(String message, Throwable cause) {
        super(message, cause);
    }
}
