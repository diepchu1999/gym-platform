package com.gym.notification.application.port.out;

import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationStatus;
import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface ReadNotificationPort {
    Optional<NotificationSource> findByCode(String code);

    PageResponse<NotificationSource> search(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            Long memberId,
            NotificationChannel channel,
            NotificationStatus status,
            OffsetDateTime scheduledFrom,
            OffsetDateTime scheduledTo,
            int pageIndex,
            int size
    ) {
    }

    record NotificationSource(
            long id,
            String code,
            long branchId,
            Long memberId,
            NotificationChannel channel,
            String templateCode,
            String payload,
            NotificationStatus status,
            OffsetDateTime scheduledAt,
            OffsetDateTime sentAt,
            OffsetDateTime failedAt,
            int retryCount,
            String lastError,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }
}
