package com.gym.privateroom.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PrivateRoomQuotaSqlContractTests {
    @Test
    void consumeAndReserveUseTheSameAuthoritativeCapacityGuard() throws IOException {
        String consume = read("consume_quota.sql");
        String reserve = read("reserve_quota.sql");

        assertTrue(consume.contains(
                "used_minutes + reserved_minutes + :minutes <= total_minutes"
        ));
        assertTrue(reserve.contains(
                "used_minutes + reserved_minutes + :minutes <= total_minutes"
        ));
    }

    @Test
    void cleanupClaimsLedgerRowsBeforeDecrementingTheirQuotaCounter()
            throws IOException {
        String sql = read("release_next_expired_reservation_batch.sql");

        assertTrue(sql.contains("FOR UPDATE SKIP LOCKED"));
        assertTrue(sql.contains("status = 'HELD'"));
        assertTrue(sql.contains("RETURNING reservation.quota_id"));
        assertTrue(sql.contains(
                "quota.reserved_minutes >= totals.released_minutes"
        ));
    }

    @Test
    void reconciliationComparesCounterWithHeldReservationLedger()
            throws IOException {
        String sql = read("reconcile_quota_reservations.sql");

        assertTrue(sql.contains("quota.reserved_minutes"));
        assertTrue(sql.contains("reservation.status = 'HELD'"));
        assertTrue(sql.contains("AS difference"));
    }

    @Test
    void paymentAndCleanupCanOnlyClaimAHeldReservationOnce() throws IOException {
        String consume = read("consume_held_reservation.sql");
        String release = read("release_held_reservation.sql");

        assertTrue(consume.contains("status = 'HELD'"));
        assertTrue(consume.contains("expires_at > :consumedAt"));
        assertTrue(consume.contains("SET status = 'CONSUMED'"));
        assertTrue(release.contains("status = 'HELD'"));
        assertTrue(release.contains("SET status = 'RELEASED'"));
    }

    @Test
    void onlyOneOrderCanClaimAPayablePrivateRoomBooking() throws IOException {
        String sql = read("claim_private_room_payment_order.sql");

        assertTrue(sql.contains("payment_order_id IS NULL"));
        assertTrue(sql.contains("paid_minutes > 0"));
        assertTrue(sql.contains("paid_extra_amount > 0"));
    }

    private static String read(String fileName) throws IOException {
        return Files.readString(Path.of(
                "src/main/resources/sql/privateroom/" + fileName
        ));
    }
}
