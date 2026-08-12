package com.gym.checkin.adapter.in.rest.member;

import com.gym.checkin.api.MemberCheckinRef;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record MemberCheckinResponse(
        String branchCode,
        String branchName,
        String checkinType,
        OffsetDateTime checkinTime,
        LocalDate checkinDate,
        String result,
        String deniedReason
) {
    static MemberCheckinResponse from(MemberCheckinRef checkin) {
        return new MemberCheckinResponse(
                checkin.branchCode(),
                checkin.branchName(),
                checkin.checkinType(),
                checkin.checkinTime(),
                checkin.checkinDate(),
                checkin.result(),
                checkin.deniedReason()
        );
    }
}
