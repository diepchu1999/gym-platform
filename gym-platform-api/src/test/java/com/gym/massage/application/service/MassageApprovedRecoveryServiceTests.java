package com.gym.massage.application.service;

import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MassageApprovedRecoveryServiceTests {
    private static final OffsetDateTime APPROVED_AT =
            OffsetDateTime.parse("2026-08-12T09:00:00Z");

    @Test
    void grantsOneCreditBoundedByThirtyDaysAndSourceVipExpiry() {
        ReadMassagePort read = mock(ReadMassagePort.class);
        WriteMassagePort write = mock(WriteMassagePort.class);
        when(read.findBookingByBookingId(22)).thenReturn(Optional.of(freeBooking(null)));
        when(write.grantRecoveryCredit(
                22,
                "INT-000022",
                APPROVED_AT,
                APPROVED_AT.plusDays(10)
        )).thenReturn(Optional.of(new WriteMassagePort.GrantedRecoveryCredit(
                5,
                "MRC-000005",
                APPROVED_AT.plusDays(10)
        )));

        var result = new MassageApprovedRecoveryService(read, write).restoreQuota(
                22, "INT-000022", APPROVED_AT
        );

        assertTrue(result.restored());
        assertFalse(result.alreadyRestored());
    }

    @Test
    void neverRestoresAgainWhenCancellationAlreadyClaimedTheBooking() {
        ReadMassagePort read = mock(ReadMassagePort.class);
        WriteMassagePort write = mock(WriteMassagePort.class);
        when(read.findBookingByBookingId(22)).thenReturn(Optional.of(
                freeBooking(APPROVED_AT.minusHours(1))
        ));

        var result = new MassageApprovedRecoveryService(read, write).restoreQuota(
                22, "INT-000022", APPROVED_AT
        );

        assertFalse(result.restored());
        assertTrue(result.alreadyRestored());
        verify(write, never()).grantRecoveryCredit(any(Long.class), any(), any(), any());
    }

    private static ReadMassagePort.MassageBookingSource freeBooking(
            OffsetDateTime restoredAt
    ) {
        return new ReadMassagePort.MassageBookingSource(
                1, 22, 2, 3, 4, true, BigDecimal.ZERO, 8L, restoredAt,
                null, null, 55L, APPROVED_AT.plusDays(10), "VND", APPROVED_AT.minusDays(1)
        );
    }
}
