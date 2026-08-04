package com.gym.finance.adapter.in.rest.admin;

import com.gym.finance.adapter.in.rest.admin.request.ApproveInstallmentRequest;
import com.gym.finance.adapter.in.rest.admin.request.CreateInstallmentRequest;
import com.gym.finance.adapter.in.rest.admin.request.RejectInstallmentRequest;
import com.gym.finance.adapter.in.rest.admin.response.InstallmentDetailResponse;
import com.gym.finance.application.command.ApproveInstallmentCommand;
import com.gym.finance.application.command.CreateInstallmentCommand;
import com.gym.finance.application.command.InstallmentActionCommand;
import com.gym.finance.application.command.RejectInstallmentCommand;
import com.gym.finance.application.port.in.ManageInstallmentUseCase;
import com.gym.finance.application.view.InstallmentDetail;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminInstallmentController {
    private final ManageInstallmentUseCase installments;

    AdminInstallmentController(ManageInstallmentUseCase installments) {
        this.installments = installments;
    }

    @PostMapping("/orders/{orderCode}/installments")
    ApiResponse<InstallmentDetailResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String orderCode,
            @RequestBody CreateInstallmentRequest request
    ) {
        return success(
                "INSTALLMENT_CREATED",
                "Installment application created",
                installments.create(CreateInstallmentCommand.from(
                        orderCode,
                        request.provider(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/installments/{applicationCode}/submit")
    ApiResponse<InstallmentDetailResponse> submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String applicationCode
    ) {
        return success(
                "INSTALLMENT_SUBMITTED",
                "Installment application submitted",
                installments.submit(action(applicationCode, jwt))
        );
    }

    @PostMapping("/installments/{applicationCode}/pending-provider-approval")
    ApiResponse<InstallmentDetailResponse> markPendingProviderApproval(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String applicationCode
    ) {
        return success(
                "INSTALLMENT_PENDING_PROVIDER_APPROVAL",
                "Installment application is pending provider approval",
                installments.markPendingProviderApproval(action(applicationCode, jwt))
        );
    }

    @PostMapping("/installments/{applicationCode}/approve")
    ApiResponse<InstallmentDetailResponse> approve(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String applicationCode,
            @RequestBody ApproveInstallmentRequest request
    ) {
        return success(
                "INSTALLMENT_APPROVED",
                "Installment application approved",
                installments.approve(ApproveInstallmentCommand.from(
                        applicationCode,
                        request.providerApplicationCode(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/installments/{applicationCode}/reject")
    ApiResponse<InstallmentDetailResponse> reject(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String applicationCode,
            @RequestBody RejectInstallmentRequest request
    ) {
        return success(
                "INSTALLMENT_REJECTED",
                "Installment application rejected",
                installments.reject(RejectInstallmentCommand.from(
                        applicationCode,
                        request.reason(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/installments/{applicationCode}/disburse")
    ApiResponse<InstallmentDetailResponse> disburse(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String applicationCode
    ) {
        return success(
                "INSTALLMENT_DISBURSED",
                "Installment disbursed and package activated",
                installments.disburse(action(applicationCode, jwt))
        );
    }

    private static InstallmentActionCommand action(String applicationCode, Jwt jwt) {
        return InstallmentActionCommand.from(applicationCode, jwt.getSubject());
    }

    private static ApiResponse<InstallmentDetailResponse> success(
            String code,
            String message,
            InstallmentDetail detail
    ) {
        return ApiResponse.success(
                code,
                message,
                InstallmentDetailResponse.fromDomain(detail)
        );
    }
}
