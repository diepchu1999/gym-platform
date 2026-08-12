package com.gym.payment.application.service;

import com.gym.payment.api.ManualRefundRef;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.ReadRefundPort;
import com.gym.payment.application.port.out.WriteRefundPort;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ManualRefundApplicationServiceTests {
    @Test
    void approverCannotMarkTheSameRefundAsPaid() {
        ReadRefundPort readPort = mock(ReadRefundPort.class);
        WriteRefundPort writePort = mock(WriteRefundPort.class);
        ManualRefundApplicationService service = new ManualRefundApplicationService(
                mock(ReadCustomerOrderPort.class), readPort, writePort
        );
        ManualRefundRef refund = refund("PENDING", null);
        when(readPort.findByCode(refund.refundCode())).thenReturn(Optional.of(refund));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.complete(
                        refund.refundCode(),
                        refund.approvedByStaffId(),
                        "Paid by bank transfer",
                        OffsetDateTime.parse("2026-08-12T03:00:00Z")
                )
        );

        assertEquals(
                "The staff member who approved a refund cannot mark the same refund as paid",
                exception.getMessage()
        );
        verify(writePort, never()).complete(
                refund.refundCode(),
                refund.approvedByStaffId(),
                "Paid by bank transfer",
                OffsetDateTime.parse("2026-08-12T03:00:00Z")
        );
    }

    private static ManualRefundRef refund(String status, Long completedBy) {
        return new ManualRefundRef(
                1L,
                "RFD-000001",
                2L,
                "ORD-000002",
                3L,
                "INT-000003",
                new BigDecimal("150000.00"),
                "VND",
                "Approved interruption",
                status,
                4L,
                completedBy,
                null,
                null,
                OffsetDateTime.parse("2026-08-12T02:00:00Z")
        );
    }
}
