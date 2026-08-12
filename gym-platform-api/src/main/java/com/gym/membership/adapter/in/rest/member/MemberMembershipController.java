package com.gym.membership.adapter.in.rest.member;

import com.gym.membership.api.MemberMembershipDirectory;
import com.gym.membership.api.MemberMembershipRef;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.security.api.MemberPrincipalService;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
class MemberMembershipController {
    private final MemberPrincipalService principalService;
    private final MemberMembershipDirectory membershipDirectory;

    MemberMembershipController(
            MemberPrincipalService principalService,
            MemberMembershipDirectory membershipDirectory
    ) {
        this.principalService = principalService;
        this.membershipDirectory = membershipDirectory;
    }

    @GetMapping("/membership")
    ApiResponse<MemberMembershipResponse> membership(@AuthenticationPrincipal Jwt jwt) {
        MemberPrincipalRef principal = principalService.resolveMemberPrincipal(jwt.getSubject());
        MemberMembershipRef membership = membershipDirectory
                .findActiveForMember(principal.id())
                .orElse(null);
        return ApiResponse.success(
                "MEMBER_MEMBERSHIP_FETCHED",
                "Member membership fetched",
                MemberMembershipResponse.from(membership)
        );
    }
}
