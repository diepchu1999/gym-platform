package com.gym.member.adapter.in.rest.member;

import com.gym.member.adapter.in.rest.member.response.OwnMemberProfileResponse;
import com.gym.member.application.port.in.GetOwnMemberProfileUseCase;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
class MemberProfileController {
    private final GetOwnMemberProfileUseCase getOwnMemberProfile;

    MemberProfileController(GetOwnMemberProfileUseCase getOwnMemberProfile) {
        this.getOwnMemberProfile = getOwnMemberProfile;
    }

    @GetMapping("/profile")
    ApiResponse<OwnMemberProfileResponse> profile(@AuthenticationPrincipal Jwt jwt) {
        OwnMemberProfileResponse response = OwnMemberProfileResponse.from(
                getOwnMemberProfile.handle(jwt.getSubject())
        );
        return ApiResponse.success("MEMBER_PROFILE_FETCHED", "Member profile fetched", response);
    }
}
