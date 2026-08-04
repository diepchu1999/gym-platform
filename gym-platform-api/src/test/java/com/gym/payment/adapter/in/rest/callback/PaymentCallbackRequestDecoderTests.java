package com.gym.payment.adapter.in.rest.callback;

import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.port.out.PaymentProviderSecurityPort;
import com.gym.payment.domain.PaymentStatus;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PaymentCallbackRequestDecoderTests {
    @Test
    void verifiesRawBytesBeforeDeserializing() throws Exception {
        PaymentProviderSecurityPort security = mock(PaymentProviderSecurityPort.class);
        ObjectMapper objectMapper = mock(ObjectMapper.class);
        PaymentCallbackRequestDecoder decoder = new PaymentCallbackRequestDecoder(
                security,
                objectMapper
        );
        byte[] rawBody = "not-json".getBytes(StandardCharsets.UTF_8);
        doThrow(DomainException.unauthorized("Invalid payment callback signature"))
                .when(security)
                .verifyCallback("MOCK", "123", "bad", rawBody);

        assertThrows(
                DomainException.class,
                () -> decoder.verifyAndDecode("MOCK", "123", "bad", rawBody)
        );

        verify(objectMapper, never()).readValue(
                rawBody,
                PaymentProviderCallbackPayload.class
        );
    }

    @Test
    void decodesOnlyAfterSuccessfulVerification() {
        PaymentProviderSecurityPort security = mock(PaymentProviderSecurityPort.class);
        PaymentCallbackRequestDecoder decoder = new PaymentCallbackRequestDecoder(
                security,
                new ObjectMapper()
        );
        byte[] rawBody = ("{"
                + "\"providerTransactionId\":\"txn-1\","
                + "\"paymentCode\":\"PAY-000001\","
                + "\"status\":\"PAID\","
                + "\"amount\":500000,"
                + "\"currency\":\"VND\""
                + "}").getBytes(StandardCharsets.UTF_8);

        PaymentCallbackCommand command = decoder.verifyAndDecode(
                "mock",
                "123",
                "signature",
                rawBody
        );

        verify(security).verifyCallback("mock", "123", "signature", rawBody);
        assertEquals("MOCK", command.provider());
        assertEquals(PaymentStatus.PAID, command.status());
        assertEquals("txn-1", command.providerTransactionId());
    }
}
