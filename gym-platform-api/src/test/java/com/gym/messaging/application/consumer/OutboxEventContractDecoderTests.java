package com.gym.messaging.application.consumer;

import com.gym.messaging.application.dispatch.OutboxEventEnvelope;
import com.gym.messaging.application.dispatch.PermanentOutboxDispatchException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutboxEventContractDecoderTests {
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OutboxEventContractDecoder decoder = new OutboxEventContractDecoder(objectMapper);

    @Test
    void decodesMembershipActivatedV1Contract() throws Exception {
        MembershipActivatedEventV1 event = decoder.decode(
                envelope("MembershipActivated", """
                        {
                          "eventVersion": 1,
                          "membershipCode": "MEM-000001",
                          "memberCode": "MBR-000001",
                          "packagePlanCode": "PLAN-YEARLY",
                          "contractCode": "CTR-000001",
                          "saleBranchCode": "HCM-Q1",
                          "effectiveFrom": "2026-08-11T03:00:00Z",
                          "effectiveTo": "2027-08-11T03:00:00Z"
                        }
                        """),
                MembershipActivatedEventV1.class
        );

        assertEquals("MEM-000001", event.membershipCode());
        assertEquals("HCM-Q1", event.saleBranchCode());
    }

    @Test
    void decodesBookingCreatedV1ContractAndIgnoresAdditionalFields() throws Exception {
        BookingCreatedEventV1 event = decoder.decode(
                envelope("BookingCreated", """
                        {
                          "eventVersion": 1,
                          "bookingCode": "BKG-000001",
                          "bookingType": "PT",
                          "status": "PENDING_PAYMENT",
                          "memberId": 11,
                          "branchId": 12,
                          "startTime": "2026-08-12T03:00:00Z",
                          "endTime": "2026-08-12T04:30:00Z",
                          "createdAt": "2026-08-11T03:00:00Z",
                          "resources": []
                        }
                        """),
                BookingCreatedEventV1.class
        );

        assertEquals("BKG-000001", event.bookingCode());
        assertEquals(11L, event.memberId());
    }

    @Test
    void decodesBookingCancellationRecordedV1Contract() throws Exception {
        BookingCancellationRecordedEventV1 event = decoder.decode(
                envelope("BookingCancellationRecorded", """
                        {
                          "eventVersion": 1,
                          "bookingCode": "BKG-000002",
                          "bookingType": "PRIVATE_ROOM",
                          "memberId": 21,
                          "branchId": 22,
                          "startTime": "2026-08-12T03:00:00Z",
                          "endTime": "2026-08-12T04:00:00Z",
                          "cancelledBy": "MEMBER",
                          "reason": "Schedule changed",
                          "cancelledAt": "2026-08-11T03:00:00Z",
                          "restorationEligible": true,
                          "refundEligible": false,
                          "quotaRestorationEligible": true
                        }
                        """),
                BookingCancellationRecordedEventV1.class
        );

        assertEquals("MEMBER", event.cancelledBy());
        assertTrue(event.quotaRestorationEligible());
    }

    @Test
    void decodesBookingNoShowRecordedV1Contract() throws Exception {
        BookingNoShowRecordedEventV1 event = decoder.decode(
                envelope("BookingNoShowRecorded", """
                        {
                          "eventVersion": 1,
                          "bookingCode": "BKG-000003",
                          "bookingType": "GROUP_CLASS",
                          "memberId": 31,
                          "branchId": 32,
                          "startTime": "2026-08-11T01:00:00Z",
                          "endTime": "2026-08-11T02:00:00Z",
                          "noShowAt": "2026-08-11T01:30:00Z",
                          "restorationEligible": false,
                          "refundEligible": false,
                          "quotaRestorationEligible": false
                        }
                        """),
                BookingNoShowRecordedEventV1.class
        );

        assertEquals(OffsetDateTime.parse("2026-08-11T01:30:00Z"), event.noShowAt());
    }

    @Test
    void missingRequiredFieldIsPermanentFailure() throws Exception {
        OutboxEventEnvelope envelope = envelope(
                "BookingNoShowRecorded",
                "{\"eventVersion\":1,\"bookingCode\":\"BKG-1\"}"
        );

        assertThrows(
                PermanentOutboxDispatchException.class,
                () -> decoder.decode(envelope, BookingNoShowRecordedEventV1.class)
        );
    }

    @Test
    void unsupportedContractVersionIsPermanentFailure() throws Exception {
        OutboxEventEnvelope envelope = new OutboxEventEnvelope(
                UUID.randomUUID(), "booking", 1L, "BookingCreated", 2,
                objectMapper.readTree("{\"eventVersion\":2}"),
                OffsetDateTime.parse("2026-08-11T03:00:00Z")
        );

        assertThrows(
                PermanentOutboxDispatchException.class,
                () -> decoder.decode(envelope, BookingCreatedEventV1.class)
        );
    }

    private OutboxEventEnvelope envelope(String eventType, String payload) throws Exception {
        return new OutboxEventEnvelope(
                UUID.randomUUID(),
                eventType.startsWith("Membership") ? "membership" : "booking",
                101L,
                eventType,
                1,
                objectMapper.readTree(payload),
                OffsetDateTime.parse("2026-08-11T03:00:00Z")
        );
    }
}
