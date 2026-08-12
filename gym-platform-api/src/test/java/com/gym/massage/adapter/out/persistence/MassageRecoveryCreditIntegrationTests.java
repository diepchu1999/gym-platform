package com.gym.massage.adapter.out.persistence;

import com.gym.massage.api.MassageApprovedRecovery;
import com.gym.massage.application.port.out.WriteMassagePort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class MassageRecoveryCreditIntegrationTests {
    private static final OffsetDateTime APPROVED_AT =
            OffsetDateTime.parse("2026-08-12T09:00:00Z");

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private MassageApprovedRecovery recovery;

    @Autowired
    private WriteMassagePort writePort;

    @Test
    void grantsOnceAndOnlyOneConcurrentBookingCanConsumeTheCredit() throws Exception {
        Fixture fixture = insertFixture();
        try {
            var firstGrant = recovery.restoreQuota(
                    fixture.sourceBookingId(), fixture.interruptionCode(), APPROVED_AT
            );
            var replay = recovery.restoreQuota(
                    fixture.sourceBookingId(), fixture.interruptionCode(), APPROVED_AT
            );

            assertTrue(firstGrant.restored());
            assertTrue(replay.alreadyRestored());
            assertEquals(1, jdbc.queryForObject(
                    "SELECT count(*) FROM massage.massage_recovery_credit "
                            + "WHERE source_booking_id = ?",
                    Integer.class,
                    fixture.sourceBookingId()
            ));
            assertEquals(APPROVED_AT.plusDays(10), jdbc.queryForObject(
                    "SELECT expires_at FROM massage.massage_recovery_credit "
                            + "WHERE source_booking_id = ?",
                    OffsetDateTime.class,
                    fixture.sourceBookingId()
            ));

            CountDownLatch start = new CountDownLatch(1);
            try (var executor = Executors.newFixedThreadPool(2)) {
                List<Future<Optional<WriteMassagePort.ConsumedRecoveryCredit>>> futures =
                        List.of(
                                executor.submit(consumeTask(
                                        start, fixture.memberId(), fixture.firstBookingId()
                                )),
                                executor.submit(consumeTask(
                                        start, fixture.memberId(), fixture.secondBookingId()
                                ))
                        );
                start.countDown();
                int winners = 0;
                for (Future<Optional<WriteMassagePort.ConsumedRecoveryCredit>> future
                        : futures) {
                    if (future.get().isPresent()) {
                        winners++;
                    }
                }
                assertEquals(1, winners);
            }

            assertEquals(1, jdbc.queryForObject(
                    "SELECT count(*) FROM massage.massage_recovery_credit "
                            + "WHERE source_booking_id = ? AND consumed_at IS NOT NULL",
                    Integer.class,
                    fixture.sourceBookingId()
            ));
        } finally {
            deleteFixture(fixture);
        }
    }

    private Callable<Optional<WriteMassagePort.ConsumedRecoveryCredit>> consumeTask(
            CountDownLatch start,
            long memberId,
            long bookingId
    ) {
        return () -> {
            start.await();
            return writePort.consumeRecoveryCredit(
                    memberId,
                    bookingId,
                    APPROVED_AT.plusDays(1),
                    APPROVED_AT.plusDays(1)
            );
        };
    }

    private Fixture insertFixture() {
        long suffix = Math.abs(UUID.randomUUID().getMostSignificantBits() % 1_000_000_000L);
        long memberId = 7_000_000_000L + suffix;
        long branchId = 8_000_000_000L + suffix;
        long sourceVipMembershipId = 9_000_000_000L + suffix;
        Long serviceId = jdbc.queryForObject(
                "INSERT INTO massage.massage_service(name, internal_duration_minutes, price) "
                        + "VALUES (?, 60, 300000) RETURNING id",
                Long.class,
                "P12 recovery fixture " + suffix
        );
        Long roomId = jdbc.queryForObject(
                "INSERT INTO massage.massage_room(branch_id, room_id, name, status) "
                        + "VALUES (?, ?, ?, 'AVAILABLE') RETURNING id",
                Long.class,
                branchId,
                10_000_000_000L + suffix,
                "P12 room " + suffix
        );
        Long weeklyUsageId = jdbc.queryForObject(
                "INSERT INTO massage.massage_weekly_usage("
                        + "member_id, week_start_date, total_free_count, free_used_count"
                        + ") VALUES (?, ?, 3, 1) RETURNING id",
                Long.class,
                memberId,
                LocalDate.of(2026, 8, 10)
        );
        long sourceBookingId = insertBooking(
                "SRC", memberId, branchId, APPROVED_AT.minusHours(1), "ABORTED"
        );
        jdbc.update(
                "INSERT INTO massage.massage_booking("
                        + "booking_id, massage_service_id, massage_room_id, massage_staff_id, "
                        + "free_quota_used, paid_amount, weekly_usage_id, currency, "
                        + "source_vip_membership_id, source_vip_valid_to"
                        + ") VALUES (?, ?, ?, ?, true, 0, ?, 'VND', ?, ?)",
                sourceBookingId,
                serviceId,
                roomId,
                11_000_000_000L + suffix,
                weeklyUsageId,
                sourceVipMembershipId,
                APPROVED_AT.plusDays(10)
        );
        long firstBookingId = insertBooking(
                "FIRST", memberId, branchId, APPROVED_AT.plusDays(1), "CONFIRMED"
        );
        long secondBookingId = insertBooking(
                "SECOND", memberId, branchId, APPROVED_AT.plusDays(2), "CONFIRMED"
        );
        return new Fixture(
                memberId,
                sourceBookingId,
                firstBookingId,
                secondBookingId,
                "INT-P12-" + suffix,
                weeklyUsageId,
                serviceId,
                roomId
        );
    }

    private long insertBooking(
            String prefix,
            long memberId,
            long branchId,
            OffsetDateTime start,
            String status
    ) {
        return jdbc.queryForObject(
                "INSERT INTO booking.booking("
                        + "booking_code, booking_type, member_id, branch_id, start_time, "
                        + "end_time, status, payment_status, used_quota_type, used_quota_amount"
                        + ") VALUES (?, 'MASSAGE', ?, ?, ?, ?, ?, 'PAID', "
                        + "'MASSAGE_FREE', 1) RETURNING id",
                Long.class,
                prefix + "-" + UUID.randomUUID().toString().substring(0, 8),
                memberId,
                branchId,
                start,
                start.plusHours(1),
                status
        );
    }

    private void deleteFixture(Fixture fixture) {
        jdbc.update(
                "DELETE FROM massage.massage_recovery_credit WHERE source_booking_id = ?",
                fixture.sourceBookingId()
        );
        jdbc.update(
                "DELETE FROM massage.massage_booking WHERE booking_id = ?",
                fixture.sourceBookingId()
        );
        jdbc.update(
                "DELETE FROM booking.booking WHERE id IN (?, ?, ?)",
                fixture.sourceBookingId(),
                fixture.firstBookingId(),
                fixture.secondBookingId()
        );
        jdbc.update(
                "DELETE FROM massage.massage_weekly_usage WHERE id = ?",
                fixture.weeklyUsageId()
        );
        jdbc.update("DELETE FROM massage.massage_room WHERE id = ?", fixture.roomId());
        jdbc.update("DELETE FROM massage.massage_service WHERE id = ?", fixture.serviceId());
    }

    private record Fixture(
            long memberId,
            long sourceBookingId,
            long firstBookingId,
            long secondBookingId,
            String interruptionCode,
            long weeklyUsageId,
            long serviceId,
            long roomId
    ) {
    }
}
