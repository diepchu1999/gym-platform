package com.gym.booking.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "kyc.identity-pepper=context-load-test-secret")
@Transactional
class MemberBookingOwnershipIntegrationTests {
    private static final long OWNER_MEMBER_ID = 9_910_001L;
    private static final long OTHER_MEMBER_ID = 9_910_002L;
    private static final String BOOKING_CODE = "BKG-P10-OWNER-PROBE";

    @Autowired
    private NamedParameterJdbcTemplate jdbc;

    @Autowired
    private MemberBookingDirectory memberBookings;

    @Test
    void postgresOwnerPredicateHidesAnotherMembersBooking() {
        OffsetDateTime start = OffsetDateTime.parse("2026-12-20T10:00:00+07:00");
        jdbc.update(
                """
                INSERT INTO booking.booking (
                    booking_code, booking_type, member_id, branch_id,
                    start_time, end_time, status, payment_status
                ) VALUES (
                    :bookingCode, 'PT', :memberId, :branchId,
                    :startTime, :endTime, 'DRAFT', 'UNPAID'
                )
                """,
                new MapSqlParameterSource()
                        .addValue("bookingCode", BOOKING_CODE, Types.VARCHAR)
                        .addValue("memberId", OWNER_MEMBER_ID, Types.BIGINT)
                        .addValue("branchId", 9_910_001L, Types.BIGINT)
                        .addValue("startTime", start, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("endTime", start.plusMinutes(90), Types.TIMESTAMP_WITH_TIMEZONE)
        );

        assertTrue(memberBookings.findDetail(OWNER_MEMBER_ID, BOOKING_CODE).isPresent());
        assertTrue(memberBookings.findDetail(OTHER_MEMBER_ID, BOOKING_CODE).isEmpty());
    }
}
