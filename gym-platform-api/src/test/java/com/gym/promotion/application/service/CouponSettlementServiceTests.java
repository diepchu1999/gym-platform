package com.gym.promotion.application.service;

import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.application.port.out.WriteCouponPort;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CouponSettlementServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T10:00:00Z");

    @Test
    void activeReservationIsConsumedAtomicallyWithItsUsageCounter() {
        ReadCouponPort readPort = mock(ReadCouponPort.class);
        WriteCouponPort writePort = mock(WriteCouponPort.class);
        CouponSettlementService service = new CouponSettlementService(readPort, writePort);
        when(writePort.consume(10L, 20L, NOW))
                .thenReturn(new WriteCouponPort.ConsumptionResult(1, 1));

        service.consumeReservedForPaidOrder(10L, 20L, NOW);

        verify(writePort).consume(10L, 20L, NOW);
    }

    @Test
    void expiredReservationRejectsPaymentWithActionableMessage() {
        ReadCouponPort readPort = mock(ReadCouponPort.class);
        WriteCouponPort writePort = mock(WriteCouponPort.class);
        CouponSettlementService service = new CouponSettlementService(readPort, writePort);
        when(writePort.consume(10L, 20L, NOW))
                .thenReturn(new WriteCouponPort.ConsumptionResult(0, 0));
        when(readPort.findReservation(10L, 20L)).thenReturn(Optional.of(
                new ReadCouponPort.ReservationSource(
                        30L, 20L, 40L, 10L, "RELEASED", NOW.minusSeconds(1)
                )
        ));

        DomainException error = assertThrows(
                DomainException.class,
                () -> service.consumeReservedForPaidOrder(10L, 20L, NOW)
        );

        assertEquals(CouponSettlementService.EXPIRED_RESERVATION_MESSAGE, error.getMessage());
    }

    @Test
    void releasingAnAlreadyConsumedCouponDoesNotRestoreItsUsage() {
        ReadCouponPort readPort = mock(ReadCouponPort.class);
        WriteCouponPort writePort = mock(WriteCouponPort.class);
        CouponSettlementService service = new CouponSettlementService(readPort, writePort);
        when(writePort.releaseForOrder(10L, NOW)).thenReturn(0);

        assertFalse(service.releaseReservedForCancelledOrder(10L, NOW));
        verify(writePort).releaseForOrder(10L, NOW);
    }
}
