package com.gym.recovery.adapter.in.rest;

import com.gym.recovery.adapter.in.rest.request.CompleteRefundRequest;
import com.gym.recovery.adapter.in.rest.request.ReviewInterruptionRequest;
import com.gym.recovery.adapter.in.rest.response.InterruptionRecoveryResponse;
import com.gym.recovery.adapter.in.rest.response.RefundResponse;
import com.gym.recovery.application.port.in.ManageServiceRecoveryUseCase;
import com.gym.recovery.application.port.in.QueryServiceRecoveryUseCase;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminServiceRecoveryController {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final ManageServiceRecoveryUseCase manageRecovery;
    private final QueryServiceRecoveryUseCase queryRecovery;

    AdminServiceRecoveryController(
            ManageServiceRecoveryUseCase manageRecovery,
            QueryServiceRecoveryUseCase queryRecovery
    ) {
        this.manageRecovery = manageRecovery;
        this.queryRecovery = queryRecovery;
    }

    @GetMapping("/booking-interruptions")
    ApiResponse<PageResponse<InterruptionRecoveryResponse>> findInterruptions(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String approvalStatus,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageParams params = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        return ApiResponse.success(
                "BOOKING_INTERRUPTION_RECOVERIES_SEARCHED",
                "Booking interruption recoveries fetched",
                queryRecovery.findInterruptions(
                                branchCode,
                                approvalStatus,
                                params.pageIndex(),
                                params.size(),
                                jwt.getSubject()
                        )
                        .map(InterruptionRecoveryResponse::fromDomain)
        );
    }

    @GetMapping("/booking-interruptions/{interruptionCode}")
    ApiResponse<InterruptionRecoveryResponse> getInterruption(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String interruptionCode
    ) {
        return ApiResponse.success(
                "BOOKING_INTERRUPTION_RECOVERY_FETCHED",
                "Booking interruption recovery fetched",
                InterruptionRecoveryResponse.fromDomain(
                        queryRecovery.getInterruption(interruptionCode, jwt.getSubject())
                )
        );
    }

    @PostMapping("/booking-interruptions/{interruptionCode}/approve")
    ApiResponse<InterruptionRecoveryResponse> approve(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String interruptionCode,
            @RequestBody ReviewInterruptionRequest request
    ) {
        return ApiResponse.success(
                "BOOKING_INTERRUPTION_RECOVERY_APPROVED",
                "Booking interruption recovery approved",
                InterruptionRecoveryResponse.fromDomain(
                        manageRecovery.approve(
                                interruptionCode,
                                request.reason(),
                                jwt.getSubject()
                        )
                )
        );
    }

    @PostMapping("/booking-interruptions/{interruptionCode}/reject")
    ApiResponse<InterruptionRecoveryResponse> reject(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String interruptionCode,
            @RequestBody ReviewInterruptionRequest request
    ) {
        return ApiResponse.success(
                "BOOKING_INTERRUPTION_RECOVERY_REJECTED",
                "Booking interruption recovery rejected",
                InterruptionRecoveryResponse.fromDomain(
                        manageRecovery.reject(
                                interruptionCode,
                                request.reason(),
                                jwt.getSubject()
                        )
                )
        );
    }

    @GetMapping("/refunds")
    ApiResponse<PageResponse<RefundResponse>> findRefunds(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageParams params = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        return ApiResponse.success(
                "REFUNDS_SEARCHED",
                "Refunds fetched",
                queryRecovery.findRefunds(
                                branchCode,
                                status,
                                params.pageIndex(),
                                params.size(),
                                jwt.getSubject()
                        )
                        .map(RefundResponse::fromDomain)
        );
    }

    @GetMapping("/refunds/{refundCode}")
    ApiResponse<RefundResponse> getRefund(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String refundCode
    ) {
        return ApiResponse.success(
                "REFUND_FETCHED",
                "Refund fetched",
                RefundResponse.fromDomain(
                        queryRecovery.getRefund(refundCode, jwt.getSubject())
                )
        );
    }

    @PostMapping("/refunds/{refundCode}/complete")
    ApiResponse<RefundResponse> completeRefund(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String refundCode,
            @RequestBody CompleteRefundRequest request
    ) {
        return ApiResponse.success(
                "REFUND_COMPLETED",
                "External refund payout recorded",
                RefundResponse.fromDomain(
                        manageRecovery.completeRefund(
                                refundCode,
                                request.completionNote(),
                                jwt.getSubject()
                        )
                )
        );
    }
}
