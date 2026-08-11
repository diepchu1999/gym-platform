package com.gym.notification.application.service;

import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationStatus;
import com.gym.notification.application.port.out.ReadNotificationPort;
import com.gym.notification.application.port.out.WriteNotificationPort;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationDeliveryServiceTests {
    private static final Instant NOW = Instant.parse("2026-08-11T03:00:00Z");
    private static final OffsetDateTime NOW_OFFSET =
            OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC);

    private final ReadNotificationPort readPort = mock(ReadNotificationPort.class);
    private final WriteNotificationPort writePort = mock(WriteNotificationPort.class);
    private final NotificationDeliveryService service = new NotificationDeliveryService(
            readPort,
            writePort,
            Clock.fixed(NOW, ZoneOffset.UTC)
    );

    @Test
    void marksPendingMessageSentUsingServerTime() {
        when(readPort.findByCode("NTF-000001")).thenReturn(Optional.of(
                source(NotificationStatus.PENDING)
        ));
        when(writePort.markSent("NTF-000001", NOW_OFFSET)).thenReturn(1);

        service.markSent("NTF-000001");

        verify(writePort).markSent("NTF-000001", NOW_OFFSET);
    }

    @Test
    void marksPendingMessageFailedAndRecordsFailure() {
        when(readPort.findByCode("NTF-000001")).thenReturn(Optional.of(
                source(NotificationStatus.PENDING)
        ));
        when(writePort.markFailed("NTF-000001", "provider timeout", NOW_OFFSET))
                .thenReturn(1);

        service.markFailed("NTF-000001", " provider timeout ");

        verify(writePort).markFailed("NTF-000001", "provider timeout", NOW_OFFSET);
    }

    @Test
    void doesNotFinalizeAnAlreadyFinalizedMessageAgain() {
        when(readPort.findByCode("NTF-000001")).thenReturn(Optional.of(
                source(NotificationStatus.SENT)
        ));

        assertThrows(DomainException.class, () -> service.markFailed(
                "NTF-000001", "late failure"
        ));

        verify(writePort, never()).markFailed(
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any()
        );
    }

    @Test
    void reportsConcurrentFinalizationWhenGuardedUpdateLoses() {
        when(readPort.findByCode("NTF-000001")).thenReturn(Optional.of(
                source(NotificationStatus.PENDING)
        ));
        when(writePort.markSent("NTF-000001", NOW_OFFSET)).thenReturn(0);

        assertThrows(DomainException.class, () -> service.markSent("NTF-000001"));
    }

    private static ReadNotificationPort.NotificationSource source(
            NotificationStatus status
    ) {
        return new ReadNotificationPort.NotificationSource(
                1L,
                "NTF-000001",
                11L,
                22L,
                NotificationChannel.SMS,
                "BOOKING_REMINDER",
                "{}",
                status,
                NOW_OFFSET,
                status == NotificationStatus.SENT ? NOW_OFFSET : null,
                status == NotificationStatus.FAILED ? NOW_OFFSET : null,
                status == NotificationStatus.FAILED ? 1 : 0,
                status == NotificationStatus.FAILED ? "provider timeout" : null,
                NOW_OFFSET,
                NOW_OFFSET
        );
    }
}
