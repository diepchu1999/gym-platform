package com.gym.groupclass.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingRef;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.view.ClassBookingDetail;
import com.gym.groupclass.domain.ClassAttendanceStatus;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class ClassBookingDetailAssembler {
    private final BookingDirectory bookingDirectory;
    private final MemberDirectory memberDirectory;

    ClassBookingDetailAssembler(
            BookingDirectory bookingDirectory,
            MemberDirectory memberDirectory
    ) {
        this.bookingDirectory = bookingDirectory;
        this.memberDirectory = memberDirectory;
    }

    ClassBookingDetail toDetail(ReadGroupClassPort.ClassBookingSource source) {
        return toDetails(List.of(source)).getFirst();
    }

    List<ClassBookingDetail> toDetails(
            List<ReadGroupClassPort.ClassBookingSource> sources
    ) {
        if (sources.isEmpty()) {
            return List.of();
        }
        Map<Long, BookingRef> bookings = bookingDirectory.findRefsByIds(
                        sources.stream()
                                .map(ReadGroupClassPort.ClassBookingSource::bookingId)
                                .collect(Collectors.toSet())
                )
                .stream()
                .collect(Collectors.toMap(BookingRef::id, Function.identity()));
        Map<Long, MemberRef> members = memberDirectory.findRefsByIds(
                        sources.stream()
                                .map(ReadGroupClassPort.ClassBookingSource::memberId)
                                .collect(Collectors.toSet())
                )
                .stream()
                .collect(Collectors.toMap(MemberRef::id, Function.identity()));

        return sources.stream()
                .map(source -> toDetail(source, bookings, members))
                .toList();
    }

    private static ClassBookingDetail toDetail(
            ReadGroupClassPort.ClassBookingSource source,
            Map<Long, BookingRef> bookings,
            Map<Long, MemberRef> members
    ) {
        BookingRef booking = requireRef(
                bookings,
                source.bookingId(),
                "booking",
                source.sessionCode()
        );
        MemberRef member = requireRef(
                members,
                source.memberId(),
                "member",
                source.sessionCode()
        );
        return new ClassBookingDetail(
                booking.code(),
                source.sessionCode(),
                member.code(),
                member.fullName(),
                source.classPassCode(),
                source.classPassId() == null ? "TRIAL" : "CLASS_PASS",
                ClassAttendanceStatus.fromBookingStatus(booking.status()),
                source.entitlementRestoredAt(),
                source.createdAt()
        );
    }

    private static <T> T requireRef(
            Map<Long, T> refs,
            long id,
            String type,
            String sessionCode
    ) {
        T ref = refs.get(id);
        if (ref == null) {
            throw DomainException.conflict(
                    "Class session " + sessionCode + " references a missing " + type
            );
        }
        return ref;
    }
}
