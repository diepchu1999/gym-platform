package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WritePaymentPort;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.Payment;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class OnlinePaymentSettlementServiceTests {
    @Test
    void paidCallbackReplayDoesNotActivateClassPassAgain() {
        OffsetDateTime now = OffsetDateTime.of(
                2026, 8, 6, 10, 0, 0, 0, ZoneOffset.UTC
        );
        BigDecimal amount = new BigDecimal("500000.00");
        Payment payment = new Payment(
                1L,
                "PAY-000001",
                2L,
                PaymentMethod.ONLINE,
                PaymentStatus.PAID,
                "MOCK",
                "txn-class-pass-1",
                "payment-key",
                amount,
                "VND",
                now,
                now,
                now
        );
        ReadPaymentPort.PaymentSource source = new ReadPaymentPort.PaymentSource(
                payment,
                "ORD-000001",
                OrderType.CLASS_PASS,
                3L,
                null
        );
        CustomerOrder order = CustomerOrder.of(
                2L,
                "ORD-000001",
                4L,
                3L,
                OrderType.CLASS_PASS,
                null,
                null,
                OrderStatus.PAID,
                amount,
                "VND",
                "order-key",
                "fingerprint",
                now,
                now
        );
        PaymentCallbackCommand command = PaymentCallbackCommand.from(
                "MOCK",
                "txn-class-pass-1",
                "PAY-000001",
                "PAID",
                amount,
                "VND"
        );
        ReadPaymentPort readPaymentPort = mock(ReadPaymentPort.class);
        WritePaymentPort writePaymentPort = mock(WritePaymentPort.class);
        ReadCustomerOrderPort readOrderPort = mock(ReadCustomerOrderPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        OrderPaymentPreparationService preparation = mock(
                OrderPaymentPreparationService.class
        );
        PaidOrderActivationService activation = mock(PaidOrderActivationService.class);
        PaymentDetailAssembler assembler = mock(PaymentDetailAssembler.class);
        PaymentDetail expected = mock(PaymentDetail.class);
        when(readPaymentPort.findByCode(payment.code())).thenReturn(Optional.of(source));
        when(readOrderPort.findById(order.id())).thenReturn(Optional.of(order));
        when(branches.findRefById(order.branchId())).thenReturn(Optional.of(
                new BranchRef(order.branchId(), "HCM-Q1", "District 1", true)
        ));
        when(assembler.toDetail(org.mockito.ArgumentMatchers.eq(source),
                org.mockito.ArgumentMatchers.any())).thenReturn(expected);
        OnlinePaymentSettlementService service = new OnlinePaymentSettlementService(
                readPaymentPort,
                writePaymentPort,
                readOrderPort,
                branches,
                preparation,
                activation,
                assembler,
                Clock.fixed(Instant.parse("2026-08-06T10:00:00Z"), ZoneOffset.UTC)
        );

        PaymentDetail result = service.settle(command);

        assertSame(expected, result);
        verifyNoInteractions(preparation, activation, writePaymentPort);
    }

    @Test
    void paidCallbackReplayDoesNotActivatePtSessionPassAgain() {
        OffsetDateTime now = OffsetDateTime.of(
                2026, 8, 10, 10, 0, 0, 0, ZoneOffset.UTC
        );
        BigDecimal amount = new BigDecimal("3000000.00");
        Payment payment = new Payment(
                11L,
                "PAY-000011",
                12L,
                PaymentMethod.ONLINE,
                PaymentStatus.PAID,
                "MOCK",
                "txn-pt-session-1",
                "payment-key-pt",
                amount,
                "VND",
                now,
                now,
                now
        );
        ReadPaymentPort.PaymentSource source = new ReadPaymentPort.PaymentSource(
                payment,
                "ORD-000012",
                OrderType.PT_SESSION,
                13L,
                null
        );
        CustomerOrder order = CustomerOrder.of(
                12L,
                "ORD-000012",
                14L,
                13L,
                OrderType.PT_SESSION,
                null,
                null,
                OrderStatus.PAID,
                amount,
                "VND",
                "order-key-pt",
                "fingerprint-pt",
                now,
                now
        );
        PaymentCallbackCommand command = PaymentCallbackCommand.from(
                "MOCK",
                "txn-pt-session-1",
                payment.code(),
                "PAID",
                amount,
                "VND"
        );
        ReadPaymentPort readPaymentPort = mock(ReadPaymentPort.class);
        WritePaymentPort writePaymentPort = mock(WritePaymentPort.class);
        ReadCustomerOrderPort readOrderPort = mock(ReadCustomerOrderPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        OrderPaymentPreparationService preparation = mock(
                OrderPaymentPreparationService.class
        );
        PaidOrderActivationService activation = mock(PaidOrderActivationService.class);
        PaymentDetailAssembler assembler = mock(PaymentDetailAssembler.class);
        PaymentDetail expected = mock(PaymentDetail.class);
        when(readPaymentPort.findByCode(payment.code())).thenReturn(Optional.of(source));
        when(readOrderPort.findById(order.id())).thenReturn(Optional.of(order));
        when(branches.findRefById(order.branchId())).thenReturn(Optional.of(
                new BranchRef(order.branchId(), "HCM-Q1", "District 1", true)
        ));
        when(assembler.toDetail(org.mockito.ArgumentMatchers.eq(source),
                org.mockito.ArgumentMatchers.any())).thenReturn(expected);
        OnlinePaymentSettlementService service = new OnlinePaymentSettlementService(
                readPaymentPort,
                writePaymentPort,
                readOrderPort,
                branches,
                preparation,
                activation,
                assembler,
                Clock.fixed(Instant.parse("2026-08-10T10:00:00Z"), ZoneOffset.UTC)
        );

        PaymentDetail result = service.settle(command);

        assertSame(expected, result);
        verifyNoInteractions(preparation, activation, writePaymentPort);
    }

    @Test
    void paidCallbackReplayDoesNotConsumePrivateRoomQuotaOrConfirmAgain() {
        OffsetDateTime now = OffsetDateTime.parse("2026-08-10T10:00:00Z");
        BigDecimal amount = new BigDecimal("300000.00");
        Payment payment = new Payment(
                21L,
                "PAY-000021",
                22L,
                PaymentMethod.ONLINE,
                PaymentStatus.PAID,
                "MOCK",
                "txn-private-room-1",
                "payment-key-room",
                amount,
                "VND",
                now,
                now,
                now
        );
        ReadPaymentPort.PaymentSource source = new ReadPaymentPort.PaymentSource(
                payment,
                "ORD-000022",
                OrderType.PRIVATE_ROOM,
                23L,
                null
        );
        CustomerOrder order = CustomerOrder.of(
                22L,
                "ORD-000022",
                24L,
                23L,
                OrderType.PRIVATE_ROOM,
                null,
                null,
                OrderStatus.PAID,
                amount,
                "VND",
                "order-key-room",
                "fingerprint-room",
                now,
                now
        );
        PaymentCallbackCommand command = PaymentCallbackCommand.from(
                "MOCK",
                payment.providerTransactionId(),
                payment.code(),
                "PAID",
                amount,
                "VND"
        );
        ReadPaymentPort readPaymentPort = mock(ReadPaymentPort.class);
        WritePaymentPort writePaymentPort = mock(WritePaymentPort.class);
        ReadCustomerOrderPort readOrderPort = mock(ReadCustomerOrderPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        OrderPaymentPreparationService preparation = mock(
                OrderPaymentPreparationService.class
        );
        PaidOrderActivationService activation = mock(PaidOrderActivationService.class);
        PaymentDetailAssembler assembler = mock(PaymentDetailAssembler.class);
        PaymentDetail expected = mock(PaymentDetail.class);
        when(readPaymentPort.findByCode(payment.code())).thenReturn(Optional.of(source));
        when(readOrderPort.findById(order.id())).thenReturn(Optional.of(order));
        when(branches.findRefById(order.branchId())).thenReturn(Optional.of(
                new BranchRef(order.branchId(), "HCM-Q1", "District 1", true)
        ));
        when(assembler.toDetail(org.mockito.ArgumentMatchers.eq(source),
                org.mockito.ArgumentMatchers.any())).thenReturn(expected);
        OnlinePaymentSettlementService service = new OnlinePaymentSettlementService(
                readPaymentPort,
                writePaymentPort,
                readOrderPort,
                branches,
                preparation,
                activation,
                assembler,
                Clock.fixed(now.toInstant(), ZoneOffset.UTC)
        );

        PaymentDetail result = service.settle(command);

        assertSame(expected, result);
        verifyNoInteractions(preparation, activation, writePaymentPort);
    }
}
