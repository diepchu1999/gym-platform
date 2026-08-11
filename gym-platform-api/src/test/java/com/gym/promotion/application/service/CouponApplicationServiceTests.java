package com.gym.promotion.application.service;

import com.gym.audit.api.AuditRecorder;
import com.gym.kyc.api.KycDirectory;
import com.gym.promotion.api.CouponApplicationRequest;
import com.gym.promotion.api.CouponPriceSnapshot;
import com.gym.promotion.api.CouponTarget;
import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.application.port.out.WriteCouponPort;
import com.gym.promotion.domain.CouponDiscountType;
import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CouponApplicationServiceTests {
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-10T10:00:00Z");
    private static final StaffPrincipalRef PRINCIPAL =
            new StaffPrincipalRef(11L, 12L, "ST-000011", "Staff Eleven");

    @Test
    void studentCouponUsesCurrentStudentVerificationAndSnapshotsEligibility() {
        ReadCouponPort readPort = mock(ReadCouponPort.class);
        WriteCouponPort writePort = mock(WriteCouponPort.class);
        KycDirectory kycDirectory = mock(KycDirectory.class);
        AuditRecorder auditRecorder = mock(AuditRecorder.class);
        CouponApplicationService service = new CouponApplicationService(
                readPort, writePort, kycDirectory, auditRecorder
        );
        when(readPort.lockByCode("STUDENT20")).thenReturn(Optional.of(coupon(true)));
        when(kycDirectory.isStudentVerificationApproved(21L, NOW)).thenReturn(true);
        when(writePort.reserve(any())).thenReturn(Optional.of(
                new WriteCouponPort.InsertedReservation(31L)
        ));

        CouponPriceSnapshot result = service.reserveForOrder(request("STUDENT20"));

        assertTrue(result.studentEligibilityVerified());
        assertEquals(new BigDecimal("200000.00"), result.discountAmount());
        assertEquals(new BigDecimal("800000.00"), result.totalAmount());
        verify(kycDirectory).isStudentVerificationApproved(21L, NOW);
        verify(writePort).reserve(any());
    }

    @Test
    void studentCouponRejectsExpiredOrMissingVerificationBeforeReservation() {
        ReadCouponPort readPort = mock(ReadCouponPort.class);
        WriteCouponPort writePort = mock(WriteCouponPort.class);
        KycDirectory kycDirectory = mock(KycDirectory.class);
        CouponApplicationService service = new CouponApplicationService(
                readPort, writePort, kycDirectory, mock(AuditRecorder.class)
        );
        when(readPort.lockByCode("STUDENT20")).thenReturn(Optional.of(coupon(true)));

        DomainException error = assertThrows(
                DomainException.class,
                () -> service.reserveForOrder(request("STUDENT20"))
        );

        assertEquals(
                "Coupon requires an approved, unexpired student verification",
                error.getMessage()
        );
        verify(writePort, never()).reserve(any());
    }

    @Test
    void ordinaryCouponDoesNotReadStudentVerification() {
        ReadCouponPort readPort = mock(ReadCouponPort.class);
        WriteCouponPort writePort = mock(WriteCouponPort.class);
        KycDirectory kycDirectory = mock(KycDirectory.class);
        CouponApplicationService service = new CouponApplicationService(
                readPort, writePort, kycDirectory, mock(AuditRecorder.class)
        );
        when(readPort.lockByCode("WELCOME20")).thenReturn(Optional.of(coupon(false)));
        when(writePort.reserve(any())).thenReturn(Optional.of(
                new WriteCouponPort.InsertedReservation(31L)
        ));

        service.reserveForOrder(request("WELCOME20"));

        verify(kycDirectory, never()).isStudentVerificationApproved(anyLong(), any());
    }

    private static CouponApplicationRequest request(String code) {
        return new CouponApplicationRequest(
                code, 21L, 22L, "ORD-000022", 23L, CouponTarget.PACKAGE,
                new BigDecimal("1000000.00"), "VND", PRINCIPAL, NOW
        );
    }

    private static ReadCouponPort.CouponSource coupon(boolean studentDiscount) {
        return new ReadCouponPort.CouponSource(
                41L, studentDiscount ? "STUDENT20" : "WELCOME20", "Test coupon",
                CouponDiscountType.PERCENT, new BigDecimal("20.00"), CouponScope.PACKAGE,
                studentDiscount, NOW.minusDays(1), NOW.plusDays(1), 100, 0, 1,
                CouponStatus.ACTIVE, NOW.minusDays(2), NOW.minusDays(2)
        );
    }
}
