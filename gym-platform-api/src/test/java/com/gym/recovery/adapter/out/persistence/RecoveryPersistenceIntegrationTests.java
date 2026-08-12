package com.gym.recovery.adapter.out.persistence;

import com.gym.booking.api.BookingInterruptionRecovery;
import com.gym.payment.api.ManualRefundRef;
import com.gym.payment.api.ManualRefundService;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class RecoveryPersistenceIntegrationTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-12T02:00:00Z");

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private BookingInterruptionRecovery bookingRecovery;

    @Autowired
    private ManualRefundService refundService;

    @Test
    void twoManagersApprovingConcurrentlyProduceExactlyOneWinner() throws Exception {
        Fixture fixture = insertInterruptionFixture();
        CountDownLatch start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> futures = List.of(
                    executor.submit(approvalTask(start, fixture.interruptionCode(), 101L)),
                    executor.submit(approvalTask(start, fixture.interruptionCode(), 102L))
            );
            start.countDown();

            int winners = 0;
            for (Future<Boolean> future : futures) {
                if (future.get()) {
                    winners++;
                }
            }

            assertEquals(1, winners);
            assertEquals("APPROVED", jdbc.queryForObject(
                    "SELECT approval_status FROM booking.booking_interruption WHERE id = ?",
                    String.class,
                    fixture.interruptionId()
            ));
        } finally {
            deleteInterruptionFixture(fixture);
        }
    }

    @Test
    void rejectedInterruptionCannotLaterBeApproved() {
        Fixture fixture = insertInterruptionFixture();
        try {
            assertTrue(bookingRecovery.reject(
                    fixture.interruptionCode(), 101L, "Insufficient evidence", NOW
            ).claimed());

            DomainException exception = assertThrows(
                    DomainException.class,
                    () -> bookingRecovery.approve(
                            fixture.interruptionCode(), 102L, "Approve anyway", NOW.plusMinutes(1)
                    )
            );

            assertTrue(exception.getMessage().contains("already REJECTED"));
        } finally {
            deleteInterruptionFixture(fixture);
        }
    }

    @Test
    void refundReplayCreatesOneVoucherAndSettlementUpdatesMoneyStateOnce() {
        PaymentFixture fixture = insertPaymentFixture();
        String interruptionCode = uniqueCode("INT");
        ManualRefundService.CreateManualRefund request = new ManualRefundService.CreateManualRefund(
                fixture.orderId(),
                fixture.branchId(),
                interruptionCode,
                201L,
                new BigDecimal("150000.00"),
                "VND",
                "Approved service interruption"
        );
        try {
            ManualRefundRef first = refundService.createPending(request);
            ManualRefundRef replay = refundService.createPending(request);

            assertEquals(first.refundCode(), replay.refundCode());
            assertEquals(1, jdbc.queryForObject(
                    "SELECT count(*) FROM payment.refund WHERE source_interruption_code = ?",
                    Integer.class,
                    interruptionCode
            ));
            assertThrows(
                    DomainException.class,
                    () -> refundService.complete(
                            first.refundCode(), 201L, "Self settlement", NOW.plusMinutes(1)
                    )
            );

            ManualRefundService.SettlementResult settled = refundService.complete(
                    first.refundCode(), 202L, "Paid by bank transfer", NOW.plusMinutes(2)
            );
            ManualRefundService.SettlementResult duplicate = refundService.complete(
                    first.refundCode(), 202L, "Paid by bank transfer", NOW.plusMinutes(3)
            );

            assertTrue(settled.completedNow());
            assertEquals(false, duplicate.completedNow());
            assertEquals("PARTIALLY_REFUNDED", jdbc.queryForObject(
                    "SELECT payment_status FROM payment.payment WHERE id = ?",
                    String.class,
                    fixture.paymentId()
            ));
            assertEquals("PARTIALLY_REFUNDED", jdbc.queryForObject(
                    "SELECT status FROM payment.customer_order WHERE id = ?",
                    String.class,
                    fixture.orderId()
            ));
        } finally {
            deletePaymentFixture(fixture, interruptionCode);
        }
    }

    private Callable<Boolean> approvalTask(
            CountDownLatch start,
            String interruptionCode,
            long reviewerId
    ) {
        return () -> {
            start.await();
            return bookingRecovery.approve(
                    interruptionCode,
                    reviewerId,
                    "Concurrent approval",
                    NOW
            ).claimed();
        };
    }

    private Fixture insertInterruptionFixture() {
        String bookingCode = uniqueCode("BKG");
        Long bookingId = jdbc.queryForObject(
                """
                INSERT INTO booking.booking(
                    booking_code, booking_type, member_id, branch_id,
                    start_time, end_time, status, payment_status
                ) VALUES (?, 'PRIVATE_ROOM', 910001, 920001, ?, ?, 'ABORTED', 'PAID')
                RETURNING id
                """,
                Long.class,
                bookingCode,
                NOW.minusHours(1),
                NOW
        );
        String interruptionCode = uniqueCode("INT");
        Long interruptionId = jdbc.queryForObject(
                """
                INSERT INTO booking.booking_interruption(
                    interruption_code, booking_id, reason, resolution, approval_status,
                    restoration_eligible, refund_eligible, quota_restoration_eligible,
                    created_by_staff_id, occurred_at
                ) VALUES (?, ?, 'FACILITY_INCIDENT', 'REFUND_PENDING', 'PENDING_APPROVAL',
                          true, true, true, 930001, ?)
                RETURNING id
                """,
                Long.class,
                interruptionCode,
                bookingId,
                NOW
        );
        return new Fixture(bookingId, bookingCode, interruptionId, interruptionCode);
    }

    private PaymentFixture insertPaymentFixture() {
        long branchId = 940001L;
        Long orderId = jdbc.queryForObject(
                """
                INSERT INTO payment.customer_order(
                    member_id, branch_id, order_type, status,
                    subtotal_amount, discount_amount, total_amount, currency
                ) VALUES (950001, ?, 'PRIVATE_ROOM', 'PAID', 300000, 0, 300000, 'VND')
                RETURNING id
                """,
                Long.class,
                branchId
        );
        Long paymentId = jdbc.queryForObject(
                """
                INSERT INTO payment.payment(
                    order_id, payment_method, payment_status, amount, currency, paid_at
                ) VALUES (?, 'COUNTER_CASH', 'PAID', 300000, 'VND', ?)
                RETURNING id
                """,
                Long.class,
                orderId,
                NOW.minusMinutes(10)
        );
        return new PaymentFixture(orderId, paymentId, branchId);
    }

    private void deleteInterruptionFixture(Fixture fixture) {
        jdbc.update("DELETE FROM booking.booking_interruption WHERE id = ?", fixture.interruptionId());
        jdbc.update("DELETE FROM booking.booking WHERE id = ?", fixture.bookingId());
    }

    private void deletePaymentFixture(PaymentFixture fixture, String interruptionCode) {
        jdbc.update(
                "DELETE FROM payment.refund_allocation WHERE refund_id IN "
                        + "(SELECT id FROM payment.refund WHERE source_interruption_code = ?)",
                interruptionCode
        );
        jdbc.update("DELETE FROM payment.refund WHERE source_interruption_code = ?", interruptionCode);
        jdbc.update("DELETE FROM payment.payment WHERE id = ?", fixture.paymentId());
        jdbc.update("DELETE FROM payment.customer_order WHERE id = ?", fixture.orderId());
    }

    private static String uniqueCode(String prefix) {
        return "P11-" + prefix + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }

    private record Fixture(
            long bookingId,
            String bookingCode,
            long interruptionId,
            String interruptionCode
    ) {
    }

    private record PaymentFixture(long orderId, long paymentId, long branchId) {
    }
}
