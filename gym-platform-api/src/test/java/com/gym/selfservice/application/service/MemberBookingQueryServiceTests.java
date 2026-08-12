package com.gym.selfservice.application.service;

import com.gym.booking.api.MemberBookingDirectory;
import com.gym.booking.api.MemberBookingRef;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.api.GroupClassBookingEnrichmentDirectory;
import com.gym.groupclass.api.GroupClassBookingEnrichmentRef;
import com.gym.massage.api.MassageBookingEnrichmentDirectory;
import com.gym.massage.api.MassageBookingEnrichmentRef;
import com.gym.privateroom.api.PrivateRoomBookingEnrichmentDirectory;
import com.gym.privateroom.api.PrivateRoomBookingEnrichmentRef;
import com.gym.pt.api.PtBookingEnrichmentDirectory;
import com.gym.pt.api.PtBookingEnrichmentRef;
import com.gym.security.api.MemberPrincipalRef;
import com.gym.security.api.MemberPrincipalService;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MemberBookingQueryServiceTests {
    private static final String SUBJECT = "00000000-0000-0000-0000-000000000091";
    private static final long MEMBER_ID = 91L;
    private static final OffsetDateTime START = OffsetDateTime.parse("2026-08-20T10:00:00+07:00");

    private final MemberPrincipalService principals = mock(MemberPrincipalService.class);
    private final MemberBookingDirectory bookings = mock(MemberBookingDirectory.class);
    private final BranchDirectory branches = mock(BranchDirectory.class);
    private final GroupClassBookingEnrichmentDirectory groupClasses =
            mock(GroupClassBookingEnrichmentDirectory.class);
    private final PtBookingEnrichmentDirectory pt = mock(PtBookingEnrichmentDirectory.class);
    private final PrivateRoomBookingEnrichmentDirectory privateRooms =
            mock(PrivateRoomBookingEnrichmentDirectory.class);
    private final MassageBookingEnrichmentDirectory massages =
            mock(MassageBookingEnrichmentDirectory.class);
    private final MemberBookingQueryService service = new MemberBookingQueryService(
            principals,
            bookings,
            branches,
            groupClasses,
            pt,
            privateRooms,
            massages
    );

    @Test
    void enrichesEachVerticalOnceForTheWholePage() {
        when(principals.resolveMemberPrincipal(SUBJECT)).thenReturn(principal());
        List<MemberBookingRef> rows = List.of(
                booking(1L, "BKG-GC", "GROUP_CLASS"),
                booking(2L, "BKG-PT", "PT"),
                booking(3L, "BKG-PR", "PRIVATE_ROOM"),
                booking(4L, "BKG-MS", "MASSAGE")
        );
        when(bookings.findPage(MEMBER_ID, 0, 20))
                .thenReturn(PageResponse.ofPageIndex(rows, 4, 0, 20));
        when(branches.findRefsByIds(anyCollection()))
                .thenReturn(List.of(new BranchRef(11L, "BR-001", "Branch", true)));
        when(groupClasses.findBookingRefsByBookingIds(anyCollection())).thenReturn(List.of(
                new GroupClassBookingEnrichmentRef(1L, "GCS-1", "GCT-1", "Yoga")
        ));
        when(pt.findBookingRefsByBookingIds(anyCollection())).thenReturn(List.of(
                new PtBookingEnrichmentRef(2L, "PTR-1", "PTT-1", "Standard")
        ));
        when(privateRooms.findBookingRefsByBookingIds(anyCollection())).thenReturn(List.of(
                new PrivateRoomBookingEnrichmentRef(3L, "PRR-1", "VIP Room", 60, 60, 0)
        ));
        when(massages.findBookingRefsByBookingIds(anyCollection())).thenReturn(List.of(
                new MassageBookingEnrichmentRef(
                        4L, "MSV-1", "Recovery", "MSR-1", "Room", 60, true
                )
        ));

        PageResponse<?> result = service.findPage(SUBJECT, 0, 20);

        assertEquals(4, result.items().size());
        assertOneBookingId(groupClasses, 1L);
        assertOneBookingId(pt, 2L);
        assertOneBookingId(privateRooms, 3L);
        assertOneBookingId(massages, 4L);
        verify(branches).findRefsByIds(anyCollection());
    }

    @Test
    void anotherMembersBookingIsReportedAsNotFound() {
        when(principals.resolveMemberPrincipal(SUBJECT)).thenReturn(principal());
        when(bookings.findDetail(MEMBER_ID, "BKG-OTHER")).thenReturn(Optional.empty());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.findDetail(SUBJECT, "BKG-OTHER")
        );

        assertEquals("Booking not found: BKG-OTHER", exception.getMessage());
        verify(bookings).findDetail(MEMBER_ID, "BKG-OTHER");
    }

    @Test
    void callsOnlyTheVerticalPresentOnThePage() {
        when(principals.resolveMemberPrincipal(SUBJECT)).thenReturn(principal());
        when(bookings.findPage(MEMBER_ID, 0, 20)).thenReturn(PageResponse.ofPageIndex(
                List.of(booking(2L, "BKG-PT", "PT")),
                1,
                0,
                20
        ));
        when(branches.findRefsByIds(anyCollection()))
                .thenReturn(List.of(new BranchRef(11L, "BR-001", "Branch", true)));
        when(pt.findBookingRefsByBookingIds(anyCollection())).thenReturn(List.of(
                new PtBookingEnrichmentRef(2L, "PTR-1", "PTT-1", "Standard")
        ));

        PageResponse<?> result = service.findPage(SUBJECT, 0, 20);

        assertEquals(1, result.items().size());
        assertOneBookingId(pt, 2L);
        verifyNoInteractions(groupClasses, privateRooms, massages);
    }

    private static MemberPrincipalRef principal() {
        return new MemberPrincipalRef(MEMBER_ID, "MEM-91", 11L, "ACTIVE");
    }

    private static MemberBookingRef booking(long id, String code, String type) {
        return new MemberBookingRef(
                id,
                code,
                type,
                11L,
                START,
                START.plusHours(1),
                "CONFIRMED",
                "PAID"
        );
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void assertOneBookingId(Object directory, long expectedId) {
        ArgumentCaptor<Collection<Long>> captor = ArgumentCaptor.forClass(Collection.class);
        if (directory instanceof GroupClassBookingEnrichmentDirectory value) {
            verify(value).findBookingRefsByBookingIds(captor.capture());
        } else if (directory instanceof PtBookingEnrichmentDirectory value) {
            verify(value).findBookingRefsByBookingIds(captor.capture());
        } else if (directory instanceof PrivateRoomBookingEnrichmentDirectory value) {
            verify(value).findBookingRefsByBookingIds(captor.capture());
        } else if (directory instanceof MassageBookingEnrichmentDirectory value) {
            verify(value).findBookingRefsByBookingIds(captor.capture());
        }
        assertEquals(List.of(expectedId), List.copyOf(captor.getValue()));
    }
}
