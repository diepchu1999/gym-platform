package com.gym.notification.api;

public interface NotificationDeliveryRecorder {
    void markSent(String notificationCode);

    void markFailed(String notificationCode, String failureReason);
}
