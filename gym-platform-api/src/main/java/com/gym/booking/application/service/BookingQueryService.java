package com.gym.booking.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingPaymentRef;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.MemberBookingDirectory;
import com.gym.booking.api.MemberBookingRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.booking.application.port.in.GetBookingCalendarUseCase;
import com.gym.booking.application.port.in.GetBookingUseCase;
import com.gym.booking.application.port.in.SearchBookingsUseCase;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.query.BookingCalendarQuery;
import com.gym.booking.application.query.GetBookingQuery;
import com.gym.booking.application.query.SearchBookingsQuery;
import com.gym.booking.application.view.BookingDetail;
import com.gym.booking.application.view.BookingEventDetail;
import com.gym.booking.application.view.BookingHoldDetail;
import com.gym.booking.application.view.BookingListItem;
import com.gym.booking.application.view.BookingResourceDetail;
import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingType;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.time.OffsetDateTime;

@Service
class BookingQueryService implements
        GetBookingUseCase,
        SearchBookingsUseCase,
        GetBookingCalendarUseCase,
        BookingDirectory,
        MemberBookingDirectory {
    private final ReadBookingPort readBookingPort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;

    BookingQueryService(
            ReadBookingPort readBookingPort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.readBookingPort = readBookingPort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
    }

    @Override
    @Transactional(readOnly = true)
    public BookingDetail handle(GetBookingQuery query) {
        ReadBookingPort.BookingDetailSource source = readBookingPort
                .findDetailByCode(query.bookingCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Booking not found: " + query.bookingCode()
                ));
        BranchRef branch = requireBranchById(source.branchId(), source.code());
        requireBookingView(query.keycloakUserId(), branch.code());
        MemberRef member = requireMemberById(source.memberId(), source.code());

        List<BookingResourceDetail> resources = readBookingPort
                .listResourceSlots(List.of(source.id()))
                .stream()
                .map(BookingQueryService::toResourceDetail)
                .toList();
        BookingHoldDetail hold = readBookingPort.findHold(source.id())
                .map(value -> new BookingHoldDetail(
                        value.expiresAt(),
                        value.status(),
                        value.createdAt()
                ))
                .orElse(null);
        List<BookingEventDetail> events = readBookingPort.listEvents(source.id()).stream()
                .map(value -> new BookingEventDetail(
                        value.eventType(),
                        value.actorType(),
                        value.note(),
                        value.createdAt()
                ))
                .toList();

        return new BookingDetail(
                source.code(),
                source.type(),
                member.code(),
                member.fullName(),
                branch.code(),
                branch.name(),
                source.startTime(),
                source.endTime(),
                source.status(),
                source.paymentStatus(),
                source.usedQuotaType(),
                source.usedQuotaAmount(),
                source.cancelledBy(),
                source.cancellationReason(),
                source.customerConfirmationDeadline(),
                source.noShowAt(),
                resources,
                hold,
                events,
                source.createdAt(),
                source.updatedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookingListItem> handle(SearchBookingsQuery query) {
        BranchRef branch = requireScopedBranch(query.branchCode(), query.keycloakUserId());
        Long memberId = resolveMemberId(query.memberCode());
        PageResponse<ReadBookingPort.BookingListSource> page = readBookingPort.search(
                new ReadBookingPort.SearchCriteria(
                        branch.id(),
                        memberId,
                        query.bookingType(),
                        query.status(),
                        query.fromTime(),
                        query.toTime(),
                        query.resourceType(),
                        query.resourceId(),
                        query.pageIndex(),
                        query.size()
                )
        );
        List<BookingListItem> items = assembleListItems(page.items(), branch);
        return PageResponse.of(
                items,
                page.total(),
                page.page(),
                page.size(),
                page.totalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingListItem> handle(BookingCalendarQuery query) {
        BranchRef branch = requireScopedBranch(query.branchCode(), query.keycloakUserId());
        Long memberId = resolveMemberId(query.memberCode());
        List<ReadBookingPort.BookingListSource> sources = readBookingPort.calendar(
                new ReadBookingPort.CalendarCriteria(
                        branch.id(),
                        memberId,
                        query.bookingType(),
                        query.status(),
                        query.fromTime(),
                        query.toTime(),
                        query.resourceType(),
                        query.resourceId()
                )
        );
        return assembleListItems(sources, branch);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookingRef> findRefByCode(String bookingCode) {
        return readBookingPort.findByCode(bookingCode)
                .map(booking -> new BookingRef(
                        booking.id(),
                        booking.code(),
                        booking.status().name()
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookingScheduleRef> findScheduleByCode(String bookingCode) {
        return readBookingPort.findByCode(bookingCode)
                .map(BookingQueryService::toScheduleRef);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookingScheduleRef> findScheduleById(long bookingId) {
        if (bookingId <= 0) {
            return Optional.empty();
        }
        return readBookingPort.findById(bookingId)
                .map(BookingQueryService::toScheduleRef);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookingPaymentRef> findPaymentRefByCode(String bookingCode) {
        if (bookingCode == null || bookingCode.isBlank()) {
            return Optional.empty();
        }
        return readBookingPort.findByCode(bookingCode.trim())
                .map(this::toPaymentRef);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookingPaymentRef> findPaymentRefById(long bookingId) {
        if (bookingId <= 0) {
            return Optional.empty();
        }
        return readBookingPort.findById(bookingId)
                .map(this::toPaymentRef);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingRef> findRefsByIds(Collection<Long> bookingIds) {
        return readBookingPort.findRefsByIds(bookingIds);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MemberBookingRef> findPage(long memberId, int pageIndex, int size) {
        if (memberId <= 0 || pageIndex < 0 || size <= 0) {
            throw DomainException.validation("Invalid member booking page request");
        }
        return readBookingPort.findMemberPage(memberId, pageIndex, size);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MemberBookingRef> findDetail(long memberId, String bookingCode) {
        if (memberId <= 0) {
            throw DomainException.validation("memberId must be positive");
        }
        String normalizedCode = Validations.requireText(bookingCode, "bookingCode");
        return readBookingPort.findMemberDetail(memberId, normalizedCode);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingScheduleRef> findSchedulesForResource(
            long branchId,
            String bookingType,
            String resourceType,
            long resourceId,
            OffsetDateTime fromTime,
            OffsetDateTime toTime
    ) {
        if (branchId <= 0 || resourceId <= 0 || fromTime == null || toTime == null
                || !toTime.isAfter(fromTime)) {
            throw DomainException.validation("Invalid booking resource calendar range");
        }
        BookingType type = requireEnum(BookingType.class, bookingType, "bookingType");
        BookingResourceType resource = requireEnum(
                BookingResourceType.class,
                resourceType,
                "resourceType"
        );
        return readBookingPort.calendar(new ReadBookingPort.CalendarCriteria(
                        branchId,
                        null,
                        type,
                        null,
                        fromTime,
                        toTime,
                        resource,
                        resourceId
                ))
                .stream()
                .map(source -> new BookingScheduleRef(
                        source.id(),
                        source.code(),
                        source.type().name(),
                        source.memberId(),
                        source.branchId(),
                        source.startTime(),
                        source.endTime(),
                        source.status().name()
                ))
                .toList();
    }

    private static <E extends Enum<E>> E requireEnum(
            Class<E> type,
            String value,
            String field
    ) {
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw DomainException.validation(field + " is invalid: " + value);
        }
    }

    private static BookingScheduleRef toScheduleRef(com.gym.booking.domain.Booking booking) {
        return new BookingScheduleRef(
                booking.id(),
                booking.code(),
                booking.type().name(),
                booking.memberId(),
                booking.branchId(),
                booking.period().startTime(),
                booking.period().endTime(),
                booking.status().name()
        );
    }

    private BookingPaymentRef toPaymentRef(com.gym.booking.domain.Booking booking) {
        ReadBookingPort.HoldSource hold = readBookingPort.findHold(booking.id())
                .orElse(null);
        return new BookingPaymentRef(
                booking.id(),
                booking.code(),
                booking.type().name(),
                booking.memberId(),
                booking.branchId(),
                booking.status().name(),
                booking.paymentStatus().name(),
                hold == null ? null : hold.expiresAt(),
                hold == null ? null : hold.status().name()
        );
    }

    private List<BookingListItem> assembleListItems(
            List<ReadBookingPort.BookingListSource> sources,
            BranchRef branch
    ) {
        if (sources.isEmpty()) {
            return List.of();
        }
        Map<Long, MemberRef> members = memberDirectory.findRefsByIds(
                        sources.stream().map(ReadBookingPort.BookingListSource::memberId).toList()
                )
                .stream()
                .collect(Collectors.toMap(MemberRef::id, Function.identity()));
        Map<Long, List<BookingResourceDetail>> resources = groupResources(
                sources.stream().map(ReadBookingPort.BookingListSource::id).toList()
        );

        return sources.stream()
                .map(source -> {
                    if (source.branchId() != branch.id()) {
                        throw DomainException.conflict(
                                "Booking query returned a row outside the authorized branch"
                        );
                    }
                    MemberRef member = members.get(source.memberId());
                    if (member == null) {
                        throw DomainException.notFound(
                                "Member not found for booking: " + source.code()
                        );
                    }
                    return new BookingListItem(
                            source.code(),
                            source.type(),
                            member.code(),
                            member.fullName(),
                            branch.code(),
                            branch.name(),
                            source.startTime(),
                            source.endTime(),
                            source.status(),
                            source.paymentStatus(),
                            List.copyOf(resources.getOrDefault(source.id(), List.of())),
                            source.holdExpiresAt(),
                            source.createdAt()
                    );
                })
                .toList();
    }

    private Map<Long, List<BookingResourceDetail>> groupResources(Collection<Long> bookingIds) {
        Map<Long, List<BookingResourceDetail>> grouped = new LinkedHashMap<>();
        for (ReadBookingPort.ResourceSlotSource source
                : readBookingPort.listResourceSlots(bookingIds)) {
            grouped.computeIfAbsent(source.bookingId(), ignored -> new ArrayList<>())
                    .add(toResourceDetail(source));
        }
        return grouped;
    }

    private BranchRef requireScopedBranch(String branchCode, String keycloakUserId) {
        BranchRef branch = branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found: " + branchCode
                ));
        requireBookingView(keycloakUserId, branch.code());
        return branch;
    }

    private BranchRef requireBranchById(long branchId, String bookingCode) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found for booking: " + bookingCode
                ));
    }

    private MemberRef requireMemberById(long memberId, String bookingCode) {
        return memberDirectory.findRefById(memberId)
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found for booking: " + bookingCode
                ));
    }

    private Long resolveMemberId(String memberCode) {
        if (memberCode == null) {
            return null;
        }
        return memberDirectory.findRefByCode(memberCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found: " + memberCode
                ))
                .id();
    }

    private void requireBookingView(String keycloakUserId, String branchCode) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branchCode,
                SecurityPermission.BOOKING_VIEW
        );
    }

    private static BookingResourceDetail toResourceDetail(
            ReadBookingPort.ResourceSlotSource source
    ) {
        return new BookingResourceDetail(
                source.resourceType(),
                source.resourceId(),
                source.startTime(),
                source.endTime(),
                source.releasedAt()
        );
    }
}
