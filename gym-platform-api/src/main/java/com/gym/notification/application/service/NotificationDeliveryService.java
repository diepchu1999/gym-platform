package com.gym.notification.application.service;

import com.gym.notification.api.NotificationDeliveryRecorder;
import com.gym.notification.api.NotificationStatus;
import com.gym.notification.application.port.out.ReadNotificationPort;
import com.gym.notification.application.port.out.WriteNotificationPort;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class NotificationDeliveryService implements NotificationDeliveryRecorder {
    private static final int MAX_FAILURE_REASON_LENGTH = 2_000;

    private final ReadNotificationPort readPort;
    private final WriteNotificationPort writePort;
    private final Clock clock;

    NotificationDeliveryService(
            ReadNotificationPort readPort,
            WriteNotificationPort writePort,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void markSent(String notificationCode) {
        ReadNotificationPort.NotificationSource source = requirePending(notificationCode);
        if (writePort.markSent(source.code(), OffsetDateTime.now(clock)) == 0) {
            throw concurrentlyModified(source.code());
        }
    }

    @Override
    @Transactional
    public void markFailed(String notificationCode, String failureReason) {
        ReadNotificationPort.NotificationSource source = requirePending(notificationCode);
        String normalizedReason = Validations.requireText(failureReason, "failureReason");
        if (normalizedReason.length() > MAX_FAILURE_REASON_LENGTH) {
            throw DomainException.validation(
                    "failureReason must not exceed " + MAX_FAILURE_REASON_LENGTH + " characters"
            );
        }
        if (writePort.markFailed(
                source.code(),
                normalizedReason,
                OffsetDateTime.now(clock)
        ) == 0) {
            throw concurrentlyModified(source.code());
        }
    }

    private ReadNotificationPort.NotificationSource requirePending(String code) {
        String normalizedCode = Validations.requireText(code, "notificationCode");
        ReadNotificationPort.NotificationSource source = readPort.findByCode(normalizedCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Notification not found: " + normalizedCode
                ));
        if (source.status() != NotificationStatus.PENDING) {
            throw DomainException.conflict(
                    "Notification is already finalized with status "
                            + source.status() + ": " + source.code()
            );
        }
        return source;
    }

    private static DomainException concurrentlyModified(String code) {
        return DomainException.conflict(
                "Notification was concurrently finalized: " + code
        );
    }
}
