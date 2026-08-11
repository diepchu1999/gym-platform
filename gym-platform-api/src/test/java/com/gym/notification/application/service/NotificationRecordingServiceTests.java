package com.gym.notification.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationRequest;
import com.gym.notification.api.NotificationStatus;
import com.gym.notification.application.port.out.WriteNotificationPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationRecordingServiceTests {
    private static final Instant NOW = Instant.parse("2026-08-11T03:00:00Z");

    @Test
    void enqueuesPendingMessageWithResolvedLogicalReferencesAndServerTime() {
        WriteNotificationPort writePort = mock(WriteNotificationPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        MemberDirectory members = mock(MemberDirectory.class);
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        when(branches.findRefByCode("BR-HCM")).thenReturn(Optional.of(
                new BranchRef(11L, "BR-HCM", "HCM", true)
        ));
        when(members.findRefByCode("MB-001")).thenReturn(Optional.of(
                new MemberRef(
                        22L,
                        "MB-001",
                        "Member One",
                        "0909",
                        11L,
                        MemberStatus.ACTIVE
                )
        ));
        OffsetDateTime scheduledAt = OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC);
        when(writePort.enqueue(org.mockito.ArgumentMatchers.any())).thenReturn(
                new WriteNotificationPort.InsertedNotification("NTF-000001", scheduledAt)
        );
        NotificationRecordingService service = new NotificationRecordingService(
                writePort, branches, members, clock
        );

        var result = service.enqueue(new NotificationRequest(
                "BR-HCM",
                "MB-001",
                NotificationChannel.SMS,
                "BOOKING_REMINDER",
                Map.of("bookingCode", "BKG-001"),
                null
        ));

        assertEquals("NTF-000001", result.code());
        assertEquals(NotificationStatus.PENDING, result.status());
        ArgumentCaptor<WriteNotificationPort.NewNotification> captor =
                ArgumentCaptor.forClass(WriteNotificationPort.NewNotification.class);
        verify(writePort).enqueue(captor.capture());
        assertEquals(11L, captor.getValue().branchId());
        assertEquals(22L, captor.getValue().memberId());
        assertEquals(scheduledAt, captor.getValue().scheduledAt());
    }
}
