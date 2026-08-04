package com.gym.payment.adapter.in.rest.callback;

import com.gym.payment.adapter.in.rest.admin.response.PaymentDetailResponse;
import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.port.in.HandlePaymentCallbackUseCase;
import com.gym.shared.api.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
class PaymentCallbackController {
    private final PaymentCallbackRequestDecoder requestDecoder;
    private final HandlePaymentCallbackUseCase handlePaymentCallback;

    PaymentCallbackController(
            PaymentCallbackRequestDecoder requestDecoder,
            HandlePaymentCallbackUseCase handlePaymentCallback
    ) {
        this.requestDecoder = requestDecoder;
        this.handlePaymentCallback = handlePaymentCallback;
    }

    @PostMapping(
            path = "/callback/{provider}",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    ApiResponse<PaymentDetailResponse> callback(
            @PathVariable String provider,
            @RequestHeader(value = "X-Payment-Timestamp", required = false) String timestamp,
            @RequestHeader(value = "X-Payment-Signature", required = false) String signature,
            @RequestBody byte[] rawBody
    ) {
        PaymentCallbackCommand command = requestDecoder.verifyAndDecode(
                provider,
                timestamp,
                signature,
                rawBody
        );
        return ApiResponse.success(
                "PAYMENT_CALLBACK_PROCESSED",
                "Payment callback processed",
                PaymentDetailResponse.fromDomain(handlePaymentCallback.handle(command))
        );
    }
}
