package com.gym.selfservice.adapter.in.rest.member;

import com.gym.selfservice.application.port.in.GetMemberEntitlementsUseCase;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
class MemberEntitlementController {
    private final GetMemberEntitlementsUseCase getMemberEntitlements;

    MemberEntitlementController(GetMemberEntitlementsUseCase getMemberEntitlements) {
        this.getMemberEntitlements = getMemberEntitlements;
    }

    @GetMapping("/entitlements")
    ApiResponse<MemberEntitlementsResponse> entitlements(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(
                "MEMBER_ENTITLEMENTS_FETCHED",
                "Member entitlements fetched",
                MemberEntitlementsResponse.from(
                        getMemberEntitlements.handle(jwt.getSubject())
                )
        );
    }
}
