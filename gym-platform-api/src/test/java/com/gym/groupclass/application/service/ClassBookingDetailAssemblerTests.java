package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingRef;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.view.ClassBookingDetail;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassBookingDetailAssemblerTests {
    @Test
    void resolvesBookingAndMemberReferencesInTwoBatchCalls() {
        BookingDirectory bookings = mock(BookingDirectory.class);
        MemberDirectory members = mock(MemberDirectory.class);
        ClassBookingDetailAssembler assembler = new ClassBookingDetailAssembler(
                bookings,
                members
        );
        when(bookings.findRefsByIds(anyCollection())).thenReturn(List.of(
                new BookingRef(1L, "BKG-000001", "CONFIRMED"),
                new BookingRef(2L, "BKG-000002", "ABORTED")
        ));
        when(members.findRefsByIds(anyCollection())).thenReturn(List.of(
                new MemberRef(
                        3L,
                        "MEM-001",
                        "Member",
                        null,
                        4L,
                        MemberStatus.ACTIVE
                )
        ));

        List<ClassBookingDetail> details = assembler.toDetails(List.of(
                source(10L, 1L),
                source(11L, 2L)
        ));

        assertEquals(2, details.size());
        assertEquals("BOOKED", details.get(0).attendanceStatus().name());
        assertEquals("ATTENDED", details.get(1).attendanceStatus().name());
        verify(bookings, times(1)).findRefsByIds(anyCollection());
        verify(members, times(1)).findRefsByIds(anyCollection());
    }

    private static ReadGroupClassPort.ClassBookingSource source(long id, long bookingId) {
        return new ReadGroupClassPort.ClassBookingSource(
                id,
                bookingId,
                5L,
                "GCS-000001",
                3L,
                6L,
                "GCP-000001",
                null,
                OffsetDateTime.parse("2026-08-06T10:00:00+07:00")
        );
    }
}
