package com.gym.member.adapter.in.rest.member.response;

import com.gym.member.application.view.OwnMemberProfile;
import com.gym.member.domain.Gender;
import com.gym.member.domain.MemberStatus;

import java.time.LocalDate;

public record OwnMemberProfileResponse(
        String code,
        String fullName,
        String phone,
        String email,
        Gender gender,
        LocalDate dateOfBirth,
        String homeBranchCode,
        String homeBranchName,
        boolean student,
        MemberFacingStatus status,
        String statusMessage
) {
    private static final String RESTRICTED_MESSAGE =
            "Your gym access is currently restricted. Please contact the front desk for assistance.";
    private static final String REGISTRATION_MESSAGE =
            "Your membership registration is in progress.";

    public static OwnMemberProfileResponse from(OwnMemberProfile profile) {
        MemberFacingStatus facingStatus = facingStatus(profile.internalStatus());
        String message = switch (facingStatus) {
            case ACTIVE -> null;
            case REGISTRATION_IN_PROGRESS -> REGISTRATION_MESSAGE;
            case ACCESS_RESTRICTED -> RESTRICTED_MESSAGE;
        };
        return new OwnMemberProfileResponse(
                profile.code(),
                profile.fullName(),
                profile.phone(),
                profile.email(),
                profile.gender(),
                profile.dateOfBirth(),
                profile.homeBranchCode(),
                profile.homeBranchName(),
                profile.student(),
                facingStatus,
                message
        );
    }

    private static MemberFacingStatus facingStatus(MemberStatus status) {
        return switch (status) {
            case ACTIVE -> MemberFacingStatus.ACTIVE;
            case LEAD, REGISTERED, KYC_PENDING -> MemberFacingStatus.REGISTRATION_IN_PROGRESS;
            case INACTIVE, SUSPENDED, BLACKLISTED -> MemberFacingStatus.ACCESS_RESTRICTED;
        };
    }
}
