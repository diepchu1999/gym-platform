package com.gym.booking.application.service;

import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.query.SearchBookingsQuery;
import com.gym.booking.application.view.BookingListItem;
import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingQueryServiceTests {
    @Test
    void searchRequiresBranchViewAndReturnsBusinessReferences() {
        ReadBookingPort readBookingPort = mock(ReadBookingPort.class);
        MemberDirectory memberDirectory = mock(MemberDirectory.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        BookingQueryService service = new BookingQueryService(
                readBookingPort,
                memberDirectory,
                branchDirectory,
                authorizationService
        );
        BranchRef branch = new BranchRef(2L, "HCM-Q1", "District 1", true);
        MemberRef member = new MemberRef(
                3L,
                "MEM-001",
                "Test Member",
                "0900000000",
                2L,
                MemberStatus.ACTIVE
        );
        OffsetDateTime startTime = OffsetDateTime.parse("2026-08-07T10:00:00+07:00");
        ReadBookingPort.BookingListSource source = new ReadBookingPort.BookingListSource(
                10L,
                "BKG-000001",
                BookingType.PT,
                member.id(),
                branch.id(),
                startTime,
                startTime.plusMinutes(90),
                BookingStatus.PENDING_PAYMENT,
                BookingPaymentStatus.PENDING_PAYMENT,
                startTime.minusMinutes(45),
                startTime.minusHours(1)
        );
        when(branchDirectory.findRefByCode(branch.code())).thenReturn(Optional.of(branch));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(5L, 6L, "STF-001", "Staff"));
        when(readBookingPort.search(any())).thenReturn(
                PageResponse.ofPageIndex(List.of(source), 1, 0, 20)
        );
        when(memberDirectory.findRefsByIds(any())).thenReturn(List.of(member));
        when(readBookingPort.listResourceSlots(any())).thenReturn(List.of());

        PageResponse<BookingListItem> result = service.handle(SearchBookingsQuery.from(
                branch.code(), null, null, null, null, null, null, null,
                "subject", 1, 20
        ));

        assertEquals("MEM-001", result.items().getFirst().memberCode());
        assertEquals("HCM-Q1", result.items().getFirst().branchCode());
        verify(authorizationService).requireBranchPermission(
                "subject",
                "HCM-Q1",
                SecurityPermission.BOOKING_VIEW
        );
    }
}
