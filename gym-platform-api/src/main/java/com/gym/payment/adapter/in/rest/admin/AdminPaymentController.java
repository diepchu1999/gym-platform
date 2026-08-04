package com.gym.payment.adapter.in.rest.admin;

import com.gym.payment.adapter.in.rest.admin.request.RecordCounterPaymentRequest;
import com.gym.payment.adapter.in.rest.admin.request.InitiateOnlinePaymentRequest;
import com.gym.payment.adapter.in.rest.admin.response.PaymentDetailResponse;
import com.gym.payment.adapter.in.rest.admin.response.PaymentListItemResponse;
import com.gym.payment.application.command.RecordCounterPaymentCommand;
import com.gym.payment.application.command.InitiateOnlinePaymentCommand;
import com.gym.payment.application.port.in.GetPaymentUseCase;
import com.gym.payment.application.port.in.InitiateOnlinePaymentUseCase;
import com.gym.payment.application.port.in.RecordCounterPaymentUseCase;
import com.gym.payment.application.port.in.SearchPaymentsUseCase;
import com.gym.payment.application.query.GetPaymentQuery;
import com.gym.payment.application.query.SearchPaymentsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminPaymentController {
    private final RecordCounterPaymentUseCase recordCounterPayment;
    private final InitiateOnlinePaymentUseCase initiateOnlinePayment;
    private final GetPaymentUseCase getPayment;
    private final SearchPaymentsUseCase searchPayments;

    AdminPaymentController(
            RecordCounterPaymentUseCase recordCounterPayment,
            InitiateOnlinePaymentUseCase initiateOnlinePayment,
            GetPaymentUseCase getPayment,
            SearchPaymentsUseCase searchPayments
    ) {
        this.recordCounterPayment = recordCounterPayment;
        this.initiateOnlinePayment = initiateOnlinePayment;
        this.getPayment = getPayment;
        this.searchPayments = searchPayments;
    }

    @PostMapping("/orders/{orderCode}/payments/online")
    ApiResponse<PaymentDetailResponse> initiateOnline(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String orderCode,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody InitiateOnlinePaymentRequest request
    ) {
        InitiateOnlinePaymentCommand command = InitiateOnlinePaymentCommand.from(
                orderCode,
                request.provider(),
                idempotencyKey,
                jwt.getSubject()
        );
        return ApiResponse.success(
                "ONLINE_PAYMENT_INITIATED",
                "Online payment initiated",
                PaymentDetailResponse.fromDomain(initiateOnlinePayment.handle(command))
        );
    }

    @PostMapping("/orders/{orderCode}/payments/counter")
    ApiResponse<PaymentDetailResponse> recordCounter(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String orderCode,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody RecordCounterPaymentRequest request
    ) {
        RecordCounterPaymentCommand command = RecordCounterPaymentCommand.from(
                orderCode,
                request.paymentMethod(),
                idempotencyKey,
                jwt.getSubject()
        );
        return ApiResponse.success(
                "COUNTER_PAYMENT_RECORDED",
                "Counter payment recorded and package activated",
                PaymentDetailResponse.fromDomain(recordCounterPayment.handle(command))
        );
    }

    @GetMapping("/payments/{paymentCode}")
    ApiResponse<PaymentDetailResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String paymentCode
    ) {
        return ApiResponse.success(
                "PAYMENT_FETCHED",
                "Payment fetched",
                PaymentDetailResponse.fromDomain(
                        getPayment.handle(GetPaymentQuery.from(paymentCode, jwt.getSubject()))
                )
        );
    }

    @GetMapping("/payments")
    ApiResponse<PageResponse<PaymentListItemResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String paymentMethod,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<PaymentListItemResponse> result = searchPayments.handle(
                        SearchPaymentsQuery.from(
                                branchCode,
                                status,
                                paymentMethod,
                                jwt.getSubject(),
                                page,
                                size
                        )
                )
                .map(PaymentListItemResponse::fromDomain);
        return ApiResponse.success("PAYMENTS_SEARCHED", "Payments fetched", result);
    }
}
