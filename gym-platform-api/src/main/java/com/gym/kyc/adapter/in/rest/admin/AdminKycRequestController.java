package com.gym.kyc.adapter.in.rest.admin;

import com.gym.kyc.adapter.in.rest.admin.request.KycReviewReasonRequest;
import com.gym.kyc.adapter.in.rest.admin.request.SubmitKycRequest;
import com.gym.kyc.adapter.in.rest.admin.response.KycRequestResponse;
import com.gym.kyc.application.command.ApproveKycRequestCommand;
import com.gym.kyc.application.command.RejectKycRequestCommand;
import com.gym.kyc.application.command.RequestKycResubmissionCommand;
import com.gym.kyc.application.command.SubmitKycRequestCommand;
import com.gym.kyc.application.port.in.ApproveKycRequestUseCase;
import com.gym.kyc.application.port.in.GetKycRequestUseCase;
import com.gym.kyc.application.port.in.ListMemberKycRequestsUseCase;
import com.gym.kyc.application.port.in.RejectKycRequestUseCase;
import com.gym.kyc.application.port.in.RequestKycResubmissionUseCase;
import com.gym.kyc.application.port.in.SubmitKycRequestUseCase;
import com.gym.kyc.application.query.GetKycRequestQuery;
import com.gym.kyc.application.query.ListMemberKycRequestsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.ListResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminKycRequestController {
    private final SubmitKycRequestUseCase submitKycRequest;
    private final GetKycRequestUseCase getKycRequest;
    private final ListMemberKycRequestsUseCase listMemberKycRequests;
    private final ApproveKycRequestUseCase approveKycRequest;
    private final RejectKycRequestUseCase rejectKycRequest;
    private final RequestKycResubmissionUseCase requestKycResubmission;

    AdminKycRequestController(
            SubmitKycRequestUseCase submitKycRequest,
            GetKycRequestUseCase getKycRequest,
            ListMemberKycRequestsUseCase listMemberKycRequests,
            ApproveKycRequestUseCase approveKycRequest,
            RejectKycRequestUseCase rejectKycRequest,
            RequestKycResubmissionUseCase requestKycResubmission
    ) {
        this.submitKycRequest = submitKycRequest;
        this.getKycRequest = getKycRequest;
        this.listMemberKycRequests = listMemberKycRequests;
        this.approveKycRequest = approveKycRequest;
        this.rejectKycRequest = rejectKycRequest;
        this.requestKycResubmission = requestKycResubmission;
    }

    @PostMapping("/members/{memberCode}/kyc-requests")
    ApiResponse<KycRequestResponse> submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String memberCode,
            @RequestBody SubmitKycRequest request
    ) {
        SubmitKycRequestCommand command = SubmitKycRequestCommand.from(
                memberCode,
                request.identityNumber(),
                request.frontImageKey(),
                request.backImageKey(),
                jwt.getSubject()
        );
        return ApiResponse.success(
                "KYC_REQUEST_SUBMITTED",
                "KYC request submitted",
                KycRequestResponse.fromDomain(submitKycRequest.handle(command))
        );
    }

    @GetMapping("/members/{memberCode}/kyc-requests")
    ApiResponse<ListResponse<KycRequestResponse>> listByMember(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String memberCode
    ) {
        ListResponse<KycRequestResponse> result = ListResponse.of(
                listMemberKycRequests.handle(
                                ListMemberKycRequestsQuery.from(memberCode, jwt.getSubject())
                        ).stream()
                        .map(KycRequestResponse::fromDomain)
                        .toList()
        );
        return ApiResponse.success("KYC_REQUESTS_FETCHED", "KYC requests fetched", result);
    }

    @GetMapping("/kyc-requests/{requestCode}")
    ApiResponse<KycRequestResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String requestCode
    ) {
        return ApiResponse.success(
                "KYC_REQUEST_FETCHED",
                "KYC request fetched",
                KycRequestResponse.fromDomain(
                        getKycRequest.handle(GetKycRequestQuery.from(requestCode, jwt.getSubject()))
                )
        );
    }

    @PostMapping("/kyc-requests/{requestCode}/approve")
    ApiResponse<KycRequestResponse> approve(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String requestCode
    ) {
        return ApiResponse.success(
                "KYC_REQUEST_APPROVED",
                "KYC request approved",
                KycRequestResponse.fromDomain(
                        approveKycRequest.handle(
                                ApproveKycRequestCommand.from(requestCode, jwt.getSubject())
                        )
                )
        );
    }

    @PostMapping("/kyc-requests/{requestCode}/reject")
    ApiResponse<KycRequestResponse> reject(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String requestCode,
            @RequestBody KycReviewReasonRequest request
    ) {
        return ApiResponse.success(
                "KYC_REQUEST_REJECTED",
                "KYC request rejected",
                KycRequestResponse.fromDomain(
                        rejectKycRequest.handle(
                                RejectKycRequestCommand.from(
                                        requestCode,
                                        request.reason(),
                                        jwt.getSubject()
                                )
                        )
                )
        );
    }

    @PostMapping("/kyc-requests/{requestCode}/request-resubmit")
    ApiResponse<KycRequestResponse> requestResubmission(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String requestCode,
            @RequestBody KycReviewReasonRequest request
    ) {
        return ApiResponse.success(
                "KYC_RESUBMISSION_REQUESTED",
                "KYC resubmission requested",
                KycRequestResponse.fromDomain(
                        requestKycResubmission.handle(
                                RequestKycResubmissionCommand.from(
                                        requestCode,
                                        request.reason(),
                                        jwt.getSubject()
                                )
                        )
                )
        );
    }
}
