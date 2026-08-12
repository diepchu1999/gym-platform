package com.gym.member.adapter.in.rest.admin;

import com.gym.member.adapter.in.rest.admin.request.CreateMemberRequest;
import com.gym.member.adapter.in.rest.admin.request.UpdateMemberRequest;
import com.gym.member.adapter.in.rest.admin.request.UpdateMemberStatusRequest;
import com.gym.member.adapter.in.rest.admin.request.RestoreMemberRequest;
import com.gym.member.adapter.in.rest.admin.response.MemberDetailResponse;
import com.gym.member.adapter.in.rest.admin.response.MemberAccountProvisioningResponse;
import com.gym.member.adapter.in.rest.admin.response.MemberListItemResponse;
import com.gym.member.application.command.CreateMemberCommand;
import com.gym.member.application.command.UpdateMemberCommand;
import com.gym.member.application.command.UpdateMemberStatusCommand;
import com.gym.member.application.command.RestoreMemberCommand;
import com.gym.member.application.port.in.CreateMemberUseCase;
import com.gym.member.application.port.in.ProvisionMemberAccountUseCase;
import com.gym.member.application.port.in.GetMemberUseCase;
import com.gym.member.application.port.in.SearchMembersUseCase;
import com.gym.member.application.port.in.UpdateMemberStatusUseCase;
import com.gym.member.application.port.in.UpdateMemberUseCase;
import com.gym.member.application.port.in.RestoreMemberUseCase;
import com.gym.member.application.query.SearchMembersQuery;
import com.gym.member.application.view.MemberAccountProvisioningResult;
import com.gym.member.application.view.MemberDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/members")
class AdminMemberController {
    private final CreateMemberUseCase createMemberUseCase;
    private final GetMemberUseCase getMemberUseCase;
    private final SearchMembersUseCase searchMembersUseCase;
    private final UpdateMemberUseCase updateMemberUseCase;
    private final UpdateMemberStatusUseCase updateMemberStatusUseCase;
    private final ProvisionMemberAccountUseCase provisionMemberAccountUseCase;
    private final RestoreMemberUseCase restoreMemberUseCase;
    private final BranchAuthorizationService authorizationService;

    AdminMemberController(
            CreateMemberUseCase createMemberUseCase,
            GetMemberUseCase getMemberUseCase,
            SearchMembersUseCase searchMembersUseCase,
            UpdateMemberUseCase updateMemberUseCase,
            UpdateMemberStatusUseCase updateMemberStatusUseCase,
            ProvisionMemberAccountUseCase provisionMemberAccountUseCase,
            RestoreMemberUseCase restoreMemberUseCase,
            BranchAuthorizationService authorizationService
    ) {
        this.createMemberUseCase = createMemberUseCase;
        this.getMemberUseCase = getMemberUseCase;
        this.searchMembersUseCase = searchMembersUseCase;
        this.updateMemberUseCase = updateMemberUseCase;
        this.updateMemberStatusUseCase = updateMemberStatusUseCase;
        this.provisionMemberAccountUseCase = provisionMemberAccountUseCase;
        this.restoreMemberUseCase = restoreMemberUseCase;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    ApiResponse<PageResponse<MemberListItemResponse>> search(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String branchCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<MemberListItemResponse> result = searchMembersUseCase.handle(
                        SearchMembersQuery.from(status, keyword, branchCode, page, size))
                .map(MemberListItemResponse::fromDomain);
        return ApiResponse.success("MEMBER_SEARCHED", "Members fetched", result);
    }

    @GetMapping("/{code}")
    ApiResponse<MemberDetailResponse> get(@PathVariable String code) {
        MemberDetailResponse result = MemberDetailResponse.fromDomain(getMemberUseCase.handle(code));
        return ApiResponse.success("MEMBER_FETCHED", "Member fetched", result);
    }

    @PostMapping
    ApiResponse<MemberDetailResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateMemberRequest request
    ) {
        CreateMemberCommand command = CreateMemberCommand.from(
                request.code(),
                request.fullName(),
                request.phone(),
                request.email(),
                request.gender(),
                request.dateOfBirth(),
                request.homeBranchCode()
        );
        authorizationService.requireBranchPermission(
                jwt.getSubject(),
                command.homeBranchCode(),
                SecurityPermission.MEMBER_CREATE
        );
        MemberDetailResponse response = MemberDetailResponse.fromDomain(createMemberUseCase.handle(command));
        return ApiResponse.success("MEMBER_CREATED", "Member created", response);
    }

    @PatchMapping("/{code}")
    ApiResponse<MemberDetailResponse> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String code,
            @RequestBody UpdateMemberRequest request
    ) {
        MemberDetail current = getMemberUseCase.handle(code);
        authorizationService.requireBranchPermission(
                jwt.getSubject(),
                current.homeBranchCode(),
                SecurityPermission.MEMBER_MANAGE
        );

        UpdateMemberCommand command = UpdateMemberCommand.from(
                request.fullName(),
                request.phone(),
                request.email(),
                request.gender(),
                request.dateOfBirth(),
                request.homeBranchCode()
        );
        if (command.homeBranchCode() != null
                && !command.homeBranchCode().equals(current.homeBranchCode())) {
            authorizationService.requireBranchPermission(
                    jwt.getSubject(),
                    command.homeBranchCode(),
                    SecurityPermission.MEMBER_MANAGE
            );
        }

        return ApiResponse.success(
                "MEMBER_UPDATED",
                "Member updated",
                MemberDetailResponse.fromDomain(updateMemberUseCase.handle(code, command))
        );
    }

    @PatchMapping("/{code}/status")
    ApiResponse<MemberDetailResponse> updateStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String code,
            @RequestBody UpdateMemberStatusRequest request
    ) {
        MemberDetail current = getMemberUseCase.handle(code);
        authorizationService.requireBranchPermission(
                jwt.getSubject(),
                current.homeBranchCode(),
                SecurityPermission.MEMBER_STATUS_MANAGE
        );

        UpdateMemberStatusCommand command = UpdateMemberStatusCommand.from(request.status());
        return ApiResponse.success(
                "MEMBER_STATUS_UPDATED",
                "Member status updated",
                MemberDetailResponse.fromDomain(updateMemberStatusUseCase.handle(code, command))
        );
    }

    @PostMapping("/{code}/user-account")
    ApiResponse<MemberAccountProvisioningResponse> provisionAccount(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String code
    ) {
        var result = provisionMemberAccountUseCase.handle(code, jwt.getSubject());
        boolean emailRequested = result.setupEmailStatus()
                == MemberAccountProvisioningResult.SetupEmailStatus.REQUESTED;
        String responseCode = responseCode(result, emailRequested);
        String message = emailRequested
                ? "Member account setup email requested"
                : "Member account is linked, but the setup email was not sent; retry this action";
        return ApiResponse.success(
                responseCode,
                message,
                MemberAccountProvisioningResponse.fromDomain(result)
        );
    }

    @PostMapping("/{code}/restore")
    ApiResponse<MemberDetailResponse> restore(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String code,
            @RequestBody RestoreMemberRequest request
    ) {
        return ApiResponse.success(
                "MEMBER_STATUS_RESTORED",
                "Member restored to ACTIVE",
                MemberDetailResponse.fromDomain(restoreMemberUseCase.handle(
                        code,
                        RestoreMemberCommand.from(request.reason(), jwt.getSubject())
                ))
        );
    }

    private static String responseCode(MemberAccountProvisioningResult result, boolean emailRequested) {
        if (!emailRequested) {
            return result.outcome() == MemberAccountProvisioningResult.Outcome.PROVISIONED
                    ? "MEMBER_ACCOUNT_PROVISIONED_EMAIL_RETRY_REQUIRED"
                    : "MEMBER_ACCOUNT_REINVITE_RETRY_REQUIRED";
        }
        return result.outcome() == MemberAccountProvisioningResult.Outcome.PROVISIONED
                ? "MEMBER_ACCOUNT_PROVISIONED"
                : "MEMBER_ACCOUNT_REINVITED";
    }
}
