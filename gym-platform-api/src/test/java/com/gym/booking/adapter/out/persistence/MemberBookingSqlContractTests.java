package com.gym.booking.adapter.out.persistence;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MemberBookingSqlContractTests {
    @Test
    void detailMustUseBusinessCodeAndPrincipalMemberOwnerPredicate() throws IOException {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/booking/find_member_booking_detail.sql"
        ));

        assertTrue(sql.contains("booking_code = :bookingCode"));
        assertTrue(sql.contains("member_id = :memberId"));
    }

    @Test
    void memberPageMustUseWindowCountAndOwnerPredicate() throws IOException {
        String sql = Files.readString(Path.of(
                "src/main/resources/sql/booking/find_member_booking_page.sql"
        ));

        assertTrue(sql.toLowerCase().contains("count(*) over()"));
        assertTrue(sql.contains("member_id = :memberId"));
    }
}
