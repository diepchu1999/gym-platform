package com.gym.promotion.adapter.out.persistence;

import com.gym.promotion.api.CouponTarget;
import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.application.port.out.WriteCouponPort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class CouponReservationIntegrationTests {
    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private ReadCouponPort readPort;

    @Autowired
    private WriteCouponPort writePort;

    @Test
    void twoMembersRacingForLastUsageProduceExactlyOneReservation() throws Exception {
        String code = uniqueCode("RACE");
        long couponId = insertCoupon(code, 1, 1);
        OffsetDateTime now = OffsetDateTime.parse("2026-08-10T10:00:00Z");
        CountDownLatch start = new CountDownLatch(1);

        try (var executor = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> futures = List.of(
                    executor.submit(reservationTask(start, code, 1001L, 2001L, now)),
                    executor.submit(reservationTask(start, code, 1002L, 2002L, now))
            );
            start.countDown();

            long winners = 0;
            for (Future<Boolean> future : futures) {
                if (future.get()) {
                    winners++;
                }
            }
            assertEquals(1, winners);
            assertEquals(1, reservationCount(couponId, "RESERVED"));
        } finally {
            deleteCoupon(couponId);
        }
    }

    @Test
    void oneMemberCannotExceedPerMemberLimit() {
        String code = uniqueCode("MEMBER");
        long couponId = insertCoupon(code, 10, 1);
        OffsetDateTime now = OffsetDateTime.parse("2026-08-10T10:00:00Z");
        try {
            assertTrue(reserve(code, 3001L, 4001L, now));
            assertFalse(reserve(code, 3001L, 4002L, now));
            assertEquals(1, reservationCount(couponId, "RESERVED"));
        } finally {
            deleteCoupon(couponId);
        }
    }

    @Test
    void consumedCouponIsNotReleasedByARefundOrCancellationHook() {
        String code = uniqueCode("CONSUMED");
        long couponId = insertCoupon(code, 1, 1);
        long orderId = 5001L;
        OffsetDateTime now = OffsetDateTime.parse("2026-08-10T10:00:00Z");
        try {
            assertTrue(reserve(code, 6001L, orderId, now));
            WriteCouponPort.ConsumptionResult consumed = transactions.execute(status ->
                    writePort.consume(orderId, couponId, now.plusMinutes(1))
            );
            assertTrue(consumed.consumed());

            int released = transactions.execute(status ->
                    writePort.releaseForOrder(orderId, now.plusHours(1))
            );

            assertEquals(0, released);
            assertEquals(1, reservationCount(couponId, "CONSUMED"));
            assertEquals(1, jdbc.queryForObject(
                    "SELECT used_count FROM promotion.coupon WHERE id = ?",
                    Integer.class,
                    couponId
            ));
        } finally {
            deleteCoupon(couponId);
        }
    }

    private Callable<Boolean> reservationTask(
            CountDownLatch start,
            String code,
            long memberId,
            long orderId,
            OffsetDateTime now
    ) {
        return () -> {
            start.await();
            return reserve(code, memberId, orderId, now);
        };
    }

    private boolean reserve(
            String code,
            long memberId,
            long orderId,
            OffsetDateTime now
    ) {
        return Boolean.TRUE.equals(transactions.execute(status -> {
            ReadCouponPort.CouponSource coupon = readPort.lockByCode(code).orElseThrow();
            writePort.releaseExpiredForCoupon(coupon.id(), now);
            return writePort.reserve(new WriteCouponPort.Reservation(
                    coupon.id(), memberId, orderId,
                    new BigDecimal("1000000.00"),
                    new BigDecimal("200000.00"),
                    new BigDecimal("800000.00"),
                    "VND", CouponTarget.PACKAGE, false,
                    now, now.plusMinutes(30)
            )).isPresent();
        }));
    }

    private long insertCoupon(String code, int usageLimit, int perMemberLimit) {
        return jdbc.queryForObject(
                """
                INSERT INTO promotion.coupon(
                    code, name, discount_type, discount_value, applies_to,
                    usage_limit, per_member_limit, status
                )
                VALUES (?, 'Integration test coupon', 'PERCENT', 20, 'PACKAGE', ?, ?, 'ACTIVE')
                RETURNING id
                """,
                Long.class,
                code,
                usageLimit,
                perMemberLimit
        );
    }

    private int reservationCount(long couponId, String status) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM promotion.coupon_redemption "
                        + "WHERE coupon_id = ? AND status = ?",
                Integer.class,
                couponId,
                status
        );
    }

    private void deleteCoupon(long couponId) {
        jdbc.update("DELETE FROM promotion.coupon_redemption WHERE coupon_id = ?", couponId);
        jdbc.update("DELETE FROM promotion.coupon WHERE id = ?", couponId);
    }

    private static String uniqueCode(String prefix) {
        return "CP-" + prefix + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
