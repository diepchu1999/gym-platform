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
import com.gym.selfservice.application.port.in.GetMemberBookingsUseCase;
import com.gym.selfservice.application.view.MemberBookingView;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class MemberBookingQueryService implements GetMemberBookingsUseCase {
    private static final String GROUP_CLASS = "GROUP_CLASS";
    private static final String PT = "PT";
    private static final String PRIVATE_ROOM = "PRIVATE_ROOM";
    private static final String MASSAGE = "MASSAGE";

    private final MemberPrincipalService principalService;
    private final MemberBookingDirectory bookingDirectory;
    private final BranchDirectory branchDirectory;
    private final GroupClassBookingEnrichmentDirectory groupClassDirectory;
    private final PtBookingEnrichmentDirectory ptDirectory;
    private final PrivateRoomBookingEnrichmentDirectory privateRoomDirectory;
    private final MassageBookingEnrichmentDirectory massageDirectory;

    MemberBookingQueryService(
            MemberPrincipalService principalService,
            MemberBookingDirectory bookingDirectory,
            BranchDirectory branchDirectory,
            GroupClassBookingEnrichmentDirectory groupClassDirectory,
            PtBookingEnrichmentDirectory ptDirectory,
            PrivateRoomBookingEnrichmentDirectory privateRoomDirectory,
            MassageBookingEnrichmentDirectory massageDirectory
    ) {
        this.principalService = principalService;
        this.bookingDirectory = bookingDirectory;
        this.branchDirectory = branchDirectory;
        this.groupClassDirectory = groupClassDirectory;
        this.ptDirectory = ptDirectory;
        this.privateRoomDirectory = privateRoomDirectory;
        this.massageDirectory = massageDirectory;
    }

    @Override
    public PageResponse<MemberBookingView> findPage(
            String keycloakUserId,
            int pageIndex,
            int size
    ) {
        MemberPrincipalRef principal = principalService.resolveMemberPrincipal(keycloakUserId);
        PageResponse<MemberBookingRef> page = bookingDirectory.findPage(
                principal.id(),
                pageIndex,
                size
        );
        BookingEnrichment enrichment = loadEnrichment(page.items());
        return page.map(booking -> toView(booking, enrichment));
    }

    @Override
    public MemberBookingView findDetail(String keycloakUserId, String bookingCode) {
        MemberPrincipalRef principal = principalService.resolveMemberPrincipal(keycloakUserId);
        MemberBookingRef booking = bookingDirectory.findDetail(principal.id(), bookingCode)
                .orElseThrow(() -> DomainException.notFound("Booking not found: " + bookingCode));
        return toView(booking, loadEnrichment(List.of(booking)));
    }

    private BookingEnrichment loadEnrichment(List<MemberBookingRef> bookings) {
        if (bookings.isEmpty()) {
            return BookingEnrichment.empty();
        }
        Map<Long, BranchRef> branches = branchDirectory.findRefsByIds(
                        bookings.stream().map(MemberBookingRef::branchId).distinct().toList()
                )
                .stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));
        List<Long> groupClassIds = idsOfType(bookings, GROUP_CLASS);
        List<Long> ptIds = idsOfType(bookings, PT);
        List<Long> privateRoomIds = idsOfType(bookings, PRIVATE_ROOM);
        List<Long> massageIds = idsOfType(bookings, MASSAGE);
        return new BookingEnrichment(
                branches,
                byBookingId(findGroupClasses(groupClassIds),
                        GroupClassBookingEnrichmentRef::bookingId),
                byBookingId(findPtBookings(ptIds),
                        PtBookingEnrichmentRef::bookingId),
                byBookingId(findPrivateRoomBookings(privateRoomIds),
                        PrivateRoomBookingEnrichmentRef::bookingId),
                byBookingId(findMassageBookings(massageIds),
                        MassageBookingEnrichmentRef::bookingId)
        );
    }

    private Collection<GroupClassBookingEnrichmentRef> findGroupClasses(List<Long> bookingIds) {
        return bookingIds.isEmpty()
                ? List.of()
                : groupClassDirectory.findBookingRefsByBookingIds(bookingIds);
    }

    private Collection<PtBookingEnrichmentRef> findPtBookings(List<Long> bookingIds) {
        return bookingIds.isEmpty()
                ? List.of()
                : ptDirectory.findBookingRefsByBookingIds(bookingIds);
    }

    private Collection<PrivateRoomBookingEnrichmentRef> findPrivateRoomBookings(
            List<Long> bookingIds
    ) {
        return bookingIds.isEmpty()
                ? List.of()
                : privateRoomDirectory.findBookingRefsByBookingIds(bookingIds);
    }

    private Collection<MassageBookingEnrichmentRef> findMassageBookings(List<Long> bookingIds) {
        return bookingIds.isEmpty()
                ? List.of()
                : massageDirectory.findBookingRefsByBookingIds(bookingIds);
    }

    private MemberBookingView toView(MemberBookingRef booking, BookingEnrichment enrichment) {
        BranchRef branch = enrichment.branches().get(booking.branchId());
        if (branch == null) {
            throw DomainException.notFound("Branch not found for booking: " + booking.code());
        }
        return new MemberBookingView(
                booking.code(),
                booking.type(),
                branch.code(),
                branch.name(),
                booking.startTime(),
                booking.endTime(),
                booking.status(),
                booking.paymentStatus(),
                serviceView(booking, enrichment)
        );
    }

    private static MemberBookingView.ServiceView serviceView(
            MemberBookingRef booking,
            BookingEnrichment enrichment
    ) {
        return switch (booking.type()) {
            case GROUP_CLASS -> {
                GroupClassBookingEnrichmentRef value = require(
                        enrichment.groupClasses().get(booking.id()),
                        booking
                );
                yield new MemberBookingView.ServiceView(
                        value.sessionCode(), value.classTypeName(),
                        value.classTypeCode(), null, null, null
                );
            }
            case PT -> {
                PtBookingEnrichmentRef value = require(enrichment.pt().get(booking.id()), booking);
                yield new MemberBookingView.ServiceView(
                        value.trainerCode(), value.trainerTierName(),
                        value.trainerTierCode(), null, 90, null
                );
            }
            case PRIVATE_ROOM -> {
                PrivateRoomBookingEnrichmentRef value = require(
                        enrichment.privateRooms().get(booking.id()),
                        booking
                );
                yield new MemberBookingView.ServiceView(
                        value.roomCode(), value.roomName(), null, null,
                        value.durationMinutes(), value.quotaMinutes() > 0
                );
            }
            case MASSAGE -> {
                MassageBookingEnrichmentRef value = require(
                        enrichment.massages().get(booking.id()),
                        booking
                );
                yield new MemberBookingView.ServiceView(
                        value.serviceCode(), value.serviceName(),
                        value.roomCode(), value.roomName(),
                        value.durationMinutes(), value.freeQuotaUsed()
                );
            }
            default -> throw DomainException.conflict(
                    "Unsupported member booking type: " + booking.type()
            );
        };
    }

    private static List<Long> idsOfType(List<MemberBookingRef> bookings, String type) {
        return bookings.stream()
                .filter(booking -> type.equals(booking.type()))
                .map(MemberBookingRef::id)
                .toList();
    }

    private static <T> Map<Long, T> byBookingId(
            Collection<T> values,
            Function<T, Long> bookingId
    ) {
        return values.stream().collect(Collectors.toMap(bookingId, Function.identity()));
    }

    private static <T> T require(T value, MemberBookingRef booking) {
        if (value == null) {
            throw DomainException.notFound("Service details not found for booking: " + booking.code());
        }
        return value;
    }

    private record BookingEnrichment(
            Map<Long, BranchRef> branches,
            Map<Long, GroupClassBookingEnrichmentRef> groupClasses,
            Map<Long, PtBookingEnrichmentRef> pt,
            Map<Long, PrivateRoomBookingEnrichmentRef> privateRooms,
            Map<Long, MassageBookingEnrichmentRef> massages
    ) {
        static BookingEnrichment empty() {
            return new BookingEnrichment(Map.of(), Map.of(), Map.of(), Map.of(), Map.of());
        }
    }
}
