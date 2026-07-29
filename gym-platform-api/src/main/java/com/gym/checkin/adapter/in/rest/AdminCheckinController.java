package com.gym.checkin.adapter.in.rest;

import com.gym.checkin.adapter.in.rest.response.CheckinHistoryItemResponse;
import com.gym.checkin.application.port.in.ListBranchCheckinsUseCase;
import com.gym.checkin.application.port.in.ListMemberCheckinsUseCase;
import com.gym.checkin.application.query.ListBranchCheckinsQuery;
import com.gym.checkin.application.query.ListMemberCheckinsQuery;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminCheckinController {
    private final ListMemberCheckinsUseCase listMemberCheckinsUseCase;
    private final ListBranchCheckinsUseCase listBranchCheckinsUseCase;
    private final BranchAuthorizationService authorizationService;

    AdminCheckinController(
            ListMemberCheckinsUseCase listMemberCheckinsUseCase,
            ListBranchCheckinsUseCase listBranchCheckinsUseCase,
            BranchAuthorizationService authorizationService
    ) {
        this.listMemberCheckinsUseCase = listMemberCheckinsUseCase;
        this.listBranchCheckinsUseCase = listBranchCheckinsUseCase;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/members/{memberCode}/checkins")
    ApiResponse<PageResponse<CheckinHistoryItemResponse>> listByMember(
            @PathVariable String memberCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<CheckinHistoryItemResponse> result = listMemberCheckinsUseCase
                .handle(ListMemberCheckinsQuery.from(memberCode, page, size))
                .map(CheckinHistoryItemResponse::fromDomain);
        return ApiResponse.success("MEMBER_CHECKINS_FETCHED", "Member check-ins fetched", result);
    }

    @GetMapping("/branches/{branchCode}/checkins")
    ApiResponse<PageResponse<CheckinHistoryItemResponse>> listByBranch(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String branchCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        ListBranchCheckinsQuery query = ListBranchCheckinsQuery.from(branchCode, page, size);
        authorizationService.requireBranchPermission(
                jwt.getSubject(),
                query.branchCode(),
                SecurityPermission.CHECKIN_SUPPORT
        );

        PageResponse<CheckinHistoryItemResponse> result = listBranchCheckinsUseCase
                .handle(query)
                .map(CheckinHistoryItemResponse::fromDomain);
        return ApiResponse.success("BRANCH_CHECKINS_FETCHED", "Branch check-ins fetched", result);
    }
}
