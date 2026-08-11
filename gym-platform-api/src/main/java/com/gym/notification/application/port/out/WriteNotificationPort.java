package com.gym.notification.application.port.out;

import com.gym.notification.api.NotificationChannel;

import java.time.OffsetDateTime;
import java.util.Map;

public interface WriteNotificationPort {
    InsertedNotification enqueue(NewNotification notification);

    int markSent(String notificationCode, OffsetDateTime sentAt);

    int markFailed(
            String notificationCode,
            String failureReason,
            OffsetDateTime failedAt
    );

    record NewNotification(
            long branchId,
            Long memberId,
            NotificationChannel channel,
            String templateCode,
            Map<String, ?> payload,
            OffsetDateTime scheduledAt
    ) {
    }

    record InsertedNotification(String code, OffsetDateTime scheduledAt) {
    }
}
