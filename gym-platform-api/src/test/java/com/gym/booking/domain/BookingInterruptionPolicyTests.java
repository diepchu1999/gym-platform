package com.gym.booking.domain;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingInterruptionPolicyTests {
    private static final OffsetDateTime START =
            OffsetDateTime.parse("2026-08-06T10:00:00+07:00");
    private static final OffsetDateTime INTERRUPTED_AT = START.plusMinutes(30);

    @Test
    void staffNegligenceInjuryRequiresRefundApproval() {
        assertRefundPending(BookingInterruptionReason.STAFF_NEGLIGENCE_SERIOUS_INJURY);
    }

    @Test
    void facilityIncidentRequiresRefundApproval() {
        assertRefundPending(BookingInterruptionReason.FACILITY_INCIDENT);
    }

    @Test
    void refundPendingRestoresQuotaWithoutClaimingAMoneyRefund() {
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                booking(
                        BookingStatus.IN_PROGRESS,
                        null,
                        BookingQuotaType.MASSAGE_FREE,
                        BigDecimal.ONE
                ),
                BookingInterruptionReason.FACILITY_INCIDENT,
                INTERRUPTED_AT
        );

        assertTrue(decision.restoration().restorationEligible());
        assertFalse(decision.restoration().refundEligible());
        assertTrue(decision.restoration().quotaRestorationEligible());
    }

    @Test
    void refundPendingRefundsPaidBookingWithoutClaimingQuotaRestoration() {
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                booking(BookingStatus.IN_PROGRESS),
                BookingInterruptionReason.FACILITY_INCIDENT,
                INTERRUPTED_AT
        );

        assertTrue(decision.restoration().restorationEligible());
        assertTrue(decision.restoration().refundEligible());
        assertFalse(decision.restoration().quotaRestorationEligible());
    }

    @Test
    void refundPendingSupportsBookingThatContainsPaymentAndQuotaUsage() {
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                booking(
                        BookingStatus.IN_PROGRESS,
                        BookingPaymentStatus.PAID,
                        BookingQuotaType.PT_SESSION,
                        BigDecimal.ONE
                ),
                BookingInterruptionReason.STAFF_NEGLIGENCE_SERIOUS_INJURY,
                INTERRUPTED_AT
        );

        assertTrue(decision.restoration().refundEligible());
        assertTrue(decision.restoration().quotaRestorationEligible());
    }

    @Test
    void trainerEmergencyWithoutReplacementRecordsCompensation() {
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                booking(BookingStatus.IN_PROGRESS),
                BookingInterruptionReason.TRAINER_EMERGENCY,
                INTERRUPTED_AT
        );

        assertEquals(BookingInterruptionResolution.COMPENSATION_PENDING, decision.resolution());
        assertEquals(
                BookingInterruptionApprovalStatus.NOT_REQUIRED,
                decision.approvalStatus()
        );
        assertNoRestoration(decision);
    }

    @Test
    void trainerEmergencyWithReplacementKeepsServiceRunning() {
        BookingInterruptionDecision decision =
                BookingInterruptionPolicy.evaluateResourceReassignment(
                        booking(BookingStatus.CHECKED_IN),
                        BookingInterruptionReason.TRAINER_EMERGENCY,
                        INTERRUPTED_AT
                );

        assertEquals(BookingInterruptionResolution.RESOURCE_REASSIGNED, decision.resolution());
        assertEquals(
                BookingInterruptionApprovalStatus.NOT_REQUIRED,
                decision.approvalStatus()
        );
        assertNoRestoration(decision);
    }

    @Test
    void customerRequestAndOtherReceiveNoRestoration() {
        assertNoCompensation(BookingInterruptionReason.CUSTOMER_REQUEST);
        assertNoCompensation(BookingInterruptionReason.OTHER);
    }

    @Test
    void resourceReassignmentRejectsNonTrainerEmergencyReason() {
        assertThrows(
                DomainException.class,
                () -> BookingInterruptionPolicy.evaluateResourceReassignment(
                        booking(BookingStatus.IN_PROGRESS),
                        BookingInterruptionReason.FACILITY_INCIDENT,
                        INTERRUPTED_AT
                )
        );
    }

    @Test
    void remainingResourcePeriodStartsAtInterruptionAndEndsWithBooking() {
        BookingPeriod remaining = BookingInterruptionPolicy.remainingPeriod(
                booking(BookingStatus.IN_PROGRESS),
                INTERRUPTED_AT
        );

        assertEquals(INTERRUPTED_AT, remaining.startTime());
        assertEquals(START.plusMinutes(90), remaining.endTime());
    }

    @Test
    void abortedBookingIsTerminalForInterruptionActions() {
        assertThrows(
                DomainException.class,
                () -> BookingInterruptionPolicy.evaluateAbort(
                        booking(BookingStatus.ABORTED),
                        BookingInterruptionReason.OTHER,
                        INTERRUPTED_AT
                )
        );
        assertThrows(
                DomainException.class,
                () -> BookingInterruptionPolicy.evaluateResourceReassignment(
                        booking(BookingStatus.ABORTED),
                        BookingInterruptionReason.TRAINER_EMERGENCY,
                        INTERRUPTED_AT
                )
        );
    }

    private static void assertRefundPending(BookingInterruptionReason reason) {
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                booking(BookingStatus.CHECKED_IN),
                reason,
                INTERRUPTED_AT
        );

        assertEquals(BookingInterruptionResolution.REFUND_PENDING, decision.resolution());
        assertEquals(
                BookingInterruptionApprovalStatus.PENDING_APPROVAL,
                decision.approvalStatus()
        );
        assertTrue(decision.restoration().restorationEligible());
        assertTrue(decision.restoration().refundEligible());
        assertFalse(decision.restoration().quotaRestorationEligible());
    }

    private static void assertNoCompensation(BookingInterruptionReason reason) {
        BookingInterruptionDecision decision = BookingInterruptionPolicy.evaluateAbort(
                booking(BookingStatus.CHECKED_IN),
                reason,
                INTERRUPTED_AT
        );

        assertEquals(BookingInterruptionResolution.NONE, decision.resolution());
        assertEquals(
                BookingInterruptionApprovalStatus.NOT_REQUIRED,
                decision.approvalStatus()
        );
        assertNoRestoration(decision);
    }

    private static void assertNoRestoration(BookingInterruptionDecision decision) {
        assertFalse(decision.restoration().restorationEligible());
        assertFalse(decision.restoration().refundEligible());
        assertFalse(decision.restoration().quotaRestorationEligible());
    }

    private static Booking booking(BookingStatus status) {
        return booking(status, BookingPaymentStatus.PAID, null, null);
    }

    private static Booking booking(
            BookingStatus status,
            BookingPaymentStatus paymentStatus,
            BookingQuotaType quotaType,
            BigDecimal quotaAmount
    ) {
        return new Booking(
                1L,
                "BKG-000001",
                BookingType.PT,
                2L,
                3L,
                BookingPeriod.of(START, START.plusMinutes(90)),
                status,
                paymentStatus,
                quotaType,
                quotaAmount,
                null,
                null,
                0L
        );
    }
}
