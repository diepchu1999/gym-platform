package com.gym.groupclass.adapter.in.rest;

import com.gym.groupclass.adapter.in.rest.response.MemberGroupClassEntitlementsResponse;
import com.gym.groupclass.application.port.in.GetMemberGroupClassEntitlementsUseCase;
import com.gym.groupclass.application.query.GetMemberGroupClassEntitlementsQuery;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/members")
class AdminMemberGroupClassEntitlementController {
    private final GetMemberGroupClassEntitlementsUseCase getEntitlements;

    AdminMemberGroupClassEntitlementController(
            GetMemberGroupClassEntitlementsUseCase getEntitlements
    ) {
        this.getEntitlements = getEntitlements;
    }

    @GetMapping("/{memberCode}/entitlements/group-class")
    ApiResponse<MemberGroupClassEntitlementsResponse> getEntitlements(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String memberCode,
            @RequestParam String branchCode
    ) {
        return ApiResponse.success(
                "MEMBER_GROUP_CLASS_ENTITLEMENTS_FETCHED",
                "Member group-class entitlements fetched",
                MemberGroupClassEntitlementsResponse.fromDomain(getEntitlements.handle(
                        GetMemberGroupClassEntitlementsQuery.from(
                                memberCode,
                                branchCode,
                                jwt.getSubject()
                        )
                ))
        );
    }
}
