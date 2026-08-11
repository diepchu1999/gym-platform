package com.gym.notification.api;

public interface NotificationRecorder {
    NotificationRef enqueue(NotificationRequest request);
}
