package com.gym.messaging.application.consumer;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.crm.api.NoShowCareTaskRecorder;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.dispatch.PermanentOutboxDispatchException;
import com.gym.notification.api.NotificationRecorder;
import com.gym.notification.api.NotificationRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxConsumersTests {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final BranchDirectory branches = mock(BranchDirectory.class);
    private final MemberDirectory members = mock(MemberDirectory.class);
    private final NotificationRecorder notifications = mock(NotificationRecorder.class);
    private final NoShowCareTaskRecorder careTasks = mock(NoShowCareTaskRecorder.class);
    private final OutboxEventContractDecoder decoder = new OutboxEventContractDecoder(objectMapper);
    private final OutboxEventReferenceResolver references = new OutboxEventReferenceResolver(
            branches, members
    );

    @BeforeEach
    void referencesExist() {
        when(branches.findRefById(12L)).thenReturn(Optional.of(
                new BranchRef(12L, "HCM-Q1", "District 1", true)
        ));
        when(members.findRefById(11L)).thenReturn(Optional.of(
                new MemberRef(11L, "MBR-000001", "Test Member", "0900000000", 12L,
                        MemberStatus.ACTIVE)
        ));
    }

    @Test
    void bookingNoShowEnqueuesPendingSmsContract() throws Exception {
        BookingNotificationConsumer consumer = new BookingNotificationConsumer(
                decoder, references, notifications
        );

        consumer.handle(noShowEvent());

        ArgumentCaptor<NotificationRequest> request = ArgumentCaptor.forClass(
                NotificationRequest.class
        );
        verify(notifications).enqueue(request.capture());
        assertEquals("BOOKING_NO_SHOW", request.getValue().templateCode());
        assertEquals("HCM-Q1", request.getValue().branchCode());
        assertEquals("MBR-000001", request.getValue().memberCode());
    }

    @Test
    void bookingNoShowCreatesUnassignedCrmTaskContract() throws Exception {
        BookingNoShowCrmConsumer consumer = new BookingNoShowCrmConsumer(
                decoder, references, careTasks
        );

        consumer.handle(noShowEvent());

        verify(careTasks).record(any());
    }

    @Test
    void missingLogicalReferenceIsPermanentAndCreatesNoSideEffect() throws Exception {
        when(members.findRefById(11L)).thenReturn(Optional.empty());
        BookingNotificationConsumer consumer = new BookingNotificationConsumer(
                decoder, references, notifications
        );

        assertThrows(PermanentOutboxDispatchException.class, () -> consumer.handle(noShowEvent()));
        verify(notifications, never()).enqueue(any());
    }

    private OutboxEventEnvelope noShowEvent() throws Exception {
        return new OutboxEventEnvelope(
                UUID.randomUUID(),
                "booking",
                101L,
                "BookingNoShowRecorded",
                1,
                objectMapper.readTree("""
                        {
                          "eventVersion": 1,
                          "bookingCode": "BKG-000001",
                          "bookingType": "PT",
                          "memberId": 11,
                          "branchId": 12,
                          "startTime": "2026-08-11T01:00:00Z",
                          "endTime": "2026-08-11T02:30:00Z",
                          "noShowAt": "2026-08-11T01:30:00Z",
                          "restorationEligible": false,
                          "refundEligible": false,
                          "quotaRestorationEligible": false
                        }
                        """),
                OffsetDateTime.parse("2026-08-11T01:30:00Z")
        );
    }
}
