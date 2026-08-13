package com.gym.checkin.adapter.in.rest.response;

import com.gym.checkin.application.view.CheckinMemberView;
import com.gym.checkin.application.view.CheckinScanView;
import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinResult;
import com.gym.checkin.domain.CheckinType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CheckinScanResponseTests {
    @Test
    void includesResolvedMemberForAnAllowedScan() {
        CheckinScanResponse response = CheckinScanResponse.fromDomain(new CheckinScanView(
                CheckinResult.ALLOWED,
                null,
                CheckinType.PAID,
                new CheckinMemberView("MEM-001", "Nguyen Van A")
        ));

        assertEquals("ALLOWED", response.result());
        assertEquals("PAID", response.checkinType());
        assertEquals("MEM-001", response.member().code());
        assertEquals("Nguyen Van A", response.member().fullName());
    }

    @Test
    void keepsIdentityNullWhenTheNonceCannotResolveAMember() {
        CheckinScanResponse response = CheckinScanResponse.fromDomain(new CheckinScanView(
                CheckinResult.DENIED,
                CheckinDeniedReason.QR_EXPIRED,
                null,
                null
        ));

        assertEquals("QR_EXPIRED", response.deniedReason());
        assertNull(response.checkinType());
        assertNull(response.member());
    }

    @Test
    void includesResolvedMemberForADeniedScan() {
        CheckinScanResponse response = CheckinScanResponse.fromDomain(new CheckinScanView(
                CheckinResult.DENIED,
                CheckinDeniedReason.MEMBER_BLOCKED,
                CheckinType.PAID,
                new CheckinMemberView("MEM-002", "Tran Thi B")
        ));

        assertEquals("MEMBER_BLOCKED", response.deniedReason());
        assertEquals("PAID", response.checkinType());
        assertEquals("MEM-002", response.member().code());
        assertEquals("Tran Thi B", response.member().fullName());
    }
}
