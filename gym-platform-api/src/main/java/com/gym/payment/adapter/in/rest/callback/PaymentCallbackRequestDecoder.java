package com.gym.payment.adapter.in.rest.callback;

import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.port.out.PaymentProviderSecurityPort;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
class PaymentCallbackRequestDecoder {
    private final PaymentProviderSecurityPort providerSecurity;
    private final ObjectMapper objectMapper;

    PaymentCallbackRequestDecoder(
            PaymentProviderSecurityPort providerSecurity,
            ObjectMapper objectMapper
    ) {
        this.providerSecurity = providerSecurity;
        this.objectMapper = objectMapper;
    }

    PaymentCallbackCommand verifyAndDecode(
            String provider,
            String timestamp,
            String signature,
            byte[] rawBody
    ) {
        providerSecurity.verifyCallback(provider, timestamp, signature, rawBody);
        try {
            PaymentProviderCallbackPayload payload = objectMapper.readValue(
                    rawBody,
                    PaymentProviderCallbackPayload.class
            );
            if (payload == null) {
                throw DomainException.validation("Invalid payment callback");
            }
            return PaymentCallbackCommand.from(
                    provider,
                    payload.providerTransactionId(),
                    payload.paymentCode(),
                    payload.status(),
                    payload.amount(),
                    payload.currency()
            );
        } catch (JacksonException exception) {
            throw DomainException.validation("Invalid payment callback");
        }
    }
}
