package com.gym.checkin.adapter.in.rest.member;

import com.gym.checkin.api.MemberCheckinDirectory;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.security.api.MemberPrincipalService;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
class MemberCheckinController {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final MemberPrincipalService principalService;
    private final MemberCheckinDirectory checkinDirectory;

    MemberCheckinController(
            MemberPrincipalService principalService,
            MemberCheckinDirectory checkinDirectory
    ) {
        this.principalService = principalService;
        this.checkinDirectory = checkinDirectory;
    }

    @GetMapping("/checkins")
    ApiResponse<PageResponse<MemberCheckinResponse>> checkins(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        MemberPrincipalRef principal = principalService.resolveMemberPrincipal(jwt.getSubject());
        PageParams paging = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        return ApiResponse.success(
                "MEMBER_CHECKINS_FETCHED",
                "Member check-ins fetched",
                checkinDirectory.findHistory(principal.id(), paging.pageIndex(), paging.size())
                        .map(MemberCheckinResponse::from)
        );
    }
}
