package com.gym.member.adapter.in.rest.member;

import tools.jackson.databind.ObjectMapper;
import com.gym.member.adapter.in.rest.member.response.MemberFacingStatus;
import com.gym.member.adapter.in.rest.member.response.OwnMemberProfileResponse;
import com.gym.member.application.view.OwnMemberProfile;
import com.gym.member.domain.MemberStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class OwnMemberProfileResponseTests {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @ParameterizedTest
    @EnumSource(value = MemberStatus.class, names = {"INACTIVE", "SUSPENDED", "BLACKLISTED"})
    void lockedStatusesUseOneNeutralCustomerFacingValue(MemberStatus internalStatus)
            throws Exception {
        OwnMemberProfileResponse response = OwnMemberProfileResponse.from(new OwnMemberProfile(
                "MEM-000001",
                "Member",
                "0901234567",
                "member@example.com",
                null,
                null,
                "BR-001",
                "District 1",
                false,
                internalStatus
        ));

        assertEquals(MemberFacingStatus.ACCESS_RESTRICTED, response.status());
        assertEquals(
                "Your gym access is currently restricted. Please contact the front desk for assistance.",
                response.statusMessage()
        );
        assertFalse(objectMapper.writeValueAsString(response).contains("BLACKLISTED"));
    }
}
