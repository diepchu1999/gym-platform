package com.gym.member.application.view;

import com.gym.member.domain.Gender;
import com.gym.member.domain.MemberStatus;

import java.time.LocalDate;

public record OwnMemberProfile(
        String code,
        String fullName,
        String phone,
        String email,
        Gender gender,
        LocalDate dateOfBirth,
        String homeBranchCode,
        String homeBranchName,
        boolean student,
        MemberStatus internalStatus
) {
}
