package com.gym.booking.adapter.out.persistence;

import com.gym.booking.api.GroupBookingInterruption;
import com.gym.booking.api.GroupBookingInterruptionRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
class GroupBookingInterruptionIntegrationTests {
    private static final OffsetDateTime NOW =
            OffsetDateTime.now(ZoneOffset.UTC);

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private GroupBookingInterruption groupInterruption;

    @Test
    void abortsCheckedInBookingsWithOneSetBasedStatementAndIgnoresUnarrivedMember() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String incidentCode = "GCI-TST-" + suffix;
        long checkedIn = insertBooking("CIN-" + suffix, 71_001L, "CHECKED_IN");
        long inProgress = insertBooking("IPR-" + suffix, 71_002L, "IN_PROGRESS");
        long confirmed = insertBooking("CFM-" + suffix, 71_003L, "CONFIRMED");
        try {
            var result = groupInterruption.interrupt(new GroupBookingInterruptionRequest(
                    List.of(confirmed, checkedIn, inProgress),
                    "GROUP_CLASS",
                    incidentCode,
                    "FACILITY_INCIDENT",
                    72_001L
            ));

            assertEquals(2, result.interruptions().size());
            assertEquals(1, result.ignoredTerminalBookings());
            assertEquals(2, jdbc.queryForObject(
                    "SELECT count(*) FROM booking.booking_interruption "
                            + "WHERE source_group_incident_code = ?",
                    Integer.class,
                    incidentCode
            ));
            assertEquals(2, jdbc.queryForObject(
                    "SELECT count(*) FROM booking.booking_event "
                            + "WHERE booking_id IN (?, ?) AND event_type = 'ABORTED'",
                    Integer.class,
                    checkedIn,
                    inProgress
            ));
            assertEquals("CONFIRMED", jdbc.queryForObject(
                    "SELECT status FROM booking.booking WHERE id = ?",
                    String.class,
                    confirmed
            ));
        } finally {
            jdbc.update(
                    "DELETE FROM booking.booking WHERE id IN (?, ?, ?)",
                    checkedIn,
                    inProgress,
                    confirmed
            );
        }
    }

    private long insertBooking(String code, long memberId, String status) {
        return jdbc.queryForObject(
                "INSERT INTO booking.booking("
                        + "booking_code, booking_type, member_id, branch_id, start_time, "
                        + "end_time, status, payment_status, used_quota_type, used_quota_amount"
                        + ") VALUES (?, 'GROUP_CLASS', ?, 73_001, ?, ?, ?, 'PAID', "
                        + "'CLASS_SESSION', 1) RETURNING id",
                Long.class,
                code,
                memberId,
                NOW.minusHours(1),
                NOW.plusHours(1),
                status
        );
    }
}
