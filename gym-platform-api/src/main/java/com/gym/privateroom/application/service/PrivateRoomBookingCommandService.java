package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingProvisioning;
import com.gym.booking.api.BookingRef;
import com.gym.booking.api.BookingResourceRef;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.booking.api.ConfirmedBookingRequest;
import com.gym.booking.api.PendingBookingRef;
import com.gym.booking.api.PendingPaymentBookingRequest;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.membership.api.PrivateRoomEntitlementDirectory;
import com.gym.membership.api.PrivateRoomEntitlementRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.privateroom.application.command.CreatePrivateRoomBookingCommand;
import com.gym.privateroom.application.port.in.CreatePrivateRoomBookingUseCase;
import com.gym.privateroom.application.port.in.PrivateRoomQuotaAutomationUseCase;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.port.out.WritePrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomBookingDetail;
import com.gym.privateroom.domain.PrivateRoomPricingPolicy;
import com.gym.privateroom.domain.PrivateRoomPricingQuote;
import com.gym.privateroom.domain.PrivateRoomQuotaMonth;
import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.privateroom.domain.PrivateRoomStatusPolicy;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
class PrivateRoomBookingCommandService implements CreatePrivateRoomBookingUseCase {
    private static final String BOOKING_TYPE = "PRIVATE_ROOM";
    private static final String RESOURCE_TYPE = "PRIVATE_ROOM";
    private static final String QUOTA_TYPE = "PRIVATE_ROOM_MINUTES";

    private final ReadPrivateRoomPort readPort;
    private final WritePrivateRoomPort writePort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final PrivateRoomEntitlementDirectory entitlementDirectory;
    private final BookingProvisioning bookingProvisioning;
    private final BookingDirectory bookingDirectory;
    private final BranchAuthorizationService authorizationService;
    private final PrivateRoomQuotaAutomationUseCase quotaAutomation;
    private final PrivateRoomBookingAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    PrivateRoomBookingCommandService(
            ReadPrivateRoomPort readPort,
            WritePrivateRoomPort writePort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            PrivateRoomEntitlementDirectory entitlementDirectory,
            BookingProvisioning bookingProvisioning,
            BookingDirectory bookingDirectory,
            BranchAuthorizationService authorizationService,
            PrivateRoomQuotaAutomationUseCase quotaAutomation,
            PrivateRoomBookingAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.entitlementDirectory = entitlementDirectory;
        this.bookingProvisioning = bookingProvisioning;
        this.bookingDirectory = bookingDirectory;
        this.authorizationService = authorizationService;
        this.quotaAutomation = quotaAutomation;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public PrivateRoomBookingDetail handle(CreatePrivateRoomBookingCommand command) {
        ReadPrivateRoomPort.PrivateRoomSource room = requireRoom(command.privateRoomCode());
        BranchRef branch = requireBranch(command.branchCode(), room);
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.BOOKING_MANAGE
        );
        PrivateRoomStatus lockedStatus = writePort.lockRoom(room.id())
                .orElseThrow(() -> DomainException.conflict(
                        "Private room was concurrently removed: " + room.code()
                ));
        if (PrivateRoomStatusPolicy.blocksFutureBooking(lockedStatus)) {
            throw DomainException.validation(
                    "Private room cannot be booked while status is " + lockedStatus
            );
        }

        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + command.memberCode()
                ));
        if (!"ACTIVE".equals(member.status().name())) {
            throw DomainException.validation(
                    "Member is not eligible for private-room booking (status="
                            + member.status() + ")"
            );
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        PrivateRoomEntitlementRef entitlement = entitlementDirectory
                .findPrivateRoomEntitlement(member.id(), command.period().startTime());
        WritePrivateRoomPort.QuotaBalance quota = entitlement.vip()
                ? prepareQuota(member.id(), entitlement.minutesPerMonth(), command, now)
                : null;
        int availableMinutes = quota == null ? 0 : quota.availableMinutes();
        PrivateRoomPricingQuote quote = PrivateRoomPricingPolicy.quote(
                command.period().durationMinutes(),
                availableMinutes,
                room.hourlyPrice(),
                room.currency()
        );
        if (quote.paidMinutes() > 0 && quote.paidAmount().signum() <= 0) {
            throw DomainException.validation(
                    "Private-room hourly price must be greater than zero when payment is required"
            );
        }

        CreatedBooking created = quote.paidMinutes() == 0
                ? createQuotaBooking(command, room, member, branch, actor, quota, quote)
                : createPendingBooking(command, room, member, branch, actor, quota, quote);
        WritePrivateRoomPort.InsertedPrivateRoomBooking inserted = writePort.insertBooking(
                new WritePrivateRoomPort.NewPrivateRoomBooking(
                        created.bookingId(),
                        room.id(),
                        member.id(),
                        quota == null ? null : quota.id(),
                        command.period().durationMinutes(),
                        quote.quotaMinutes(),
                        quote.paidMinutes(),
                        quote.paidAmount(),
                        room.hourlyPrice(),
                        quote.currency(),
                        created.holdExpiresAt()
                )
        );
        recordCreated(inserted.id(), created.bookingCode(), room.code(), quote, now);
        return assembler.toDetail(
                requireBooking(created.bookingCode()),
                requireOwnedBooking(created.bookingId())
        );
    }

    private WritePrivateRoomPort.QuotaBalance prepareQuota(
            long memberId,
            int entitlementMinutes,
            CreatePrivateRoomBookingCommand command,
            OffsetDateTime now
    ) {
        WritePrivateRoomPort.QuotaBalance quota = writePort.upsertQuota(
                memberId,
                PrivateRoomQuotaMonth.fromBookingStart(command.period().startTime()),
                entitlementMinutes
        );
        quotaAutomation.releaseExpiredForQuota(quota.id(), now);
        return writePort.lockQuota(quota.id())
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room monthly quota disappeared during booking"
                ));
    }

    private CreatedBooking createQuotaBooking(
            CreatePrivateRoomBookingCommand command,
            ReadPrivateRoomPort.PrivateRoomSource room,
            MemberRef member,
            BranchRef branch,
            StaffPrincipalRef actor,
            WritePrivateRoomPort.QuotaBalance quota,
            PrivateRoomPricingQuote quote
    ) {
        if (quota == null || quote.quotaMinutes() <= 0
                || writePort.consumeQuota(quota.id(), quote.quotaMinutes()) == 0) {
            throw DomainException.conflict(
                    "Private-room quota was concurrently consumed; request a fresh quote"
            );
        }
        BookingRef booking = bookingProvisioning.createConfirmedWithEntitlement(
                new ConfirmedBookingRequest(
                        BOOKING_TYPE,
                        member.id(),
                        branch.id(),
                        command.period().startTime(),
                        command.period().endTime(),
                        List.of(new BookingResourceRef(RESOURCE_TYPE, room.id())),
                        QUOTA_TYPE,
                        BigDecimal.valueOf(quote.quotaMinutes()),
                        actor.id()
                )
        );
        return new CreatedBooking(booking.id(), booking.code(), null);
    }

    private CreatedBooking createPendingBooking(
            CreatePrivateRoomBookingCommand command,
            ReadPrivateRoomPort.PrivateRoomSource room,
            MemberRef member,
            BranchRef branch,
            StaffPrincipalRef actor,
            WritePrivateRoomPort.QuotaBalance quota,
            PrivateRoomPricingQuote quote
    ) {
        PendingBookingRef booking = bookingProvisioning.createPendingPayment(
                new PendingPaymentBookingRequest(
                        BOOKING_TYPE,
                        member.id(),
                        branch.id(),
                        command.period().startTime(),
                        command.period().endTime(),
                        List.of(new BookingResourceRef(RESOURCE_TYPE, room.id())),
                        quote.quotaMinutes() == 0 ? null : QUOTA_TYPE,
                        quote.quotaMinutes() == 0
                                ? null
                                : BigDecimal.valueOf(quote.quotaMinutes()),
                        actor.id()
                )
        );
        if (quote.quotaMinutes() > 0) {
            if (quota == null || writePort.reserveQuota(
                    quota.id(),
                    quote.quotaMinutes()
            ) == 0) {
                throw DomainException.conflict(
                        "Private-room quota was concurrently reserved; request a fresh quote"
                );
            }
            writePort.insertReservation(new WritePrivateRoomPort.NewQuotaReservation(
                    booking.id(),
                    quota.id(),
                    quote.quotaMinutes(),
                    booking.holdExpiresAt()
            ));
        }
        return new CreatedBooking(booking.id(), booking.code(), booking.holdExpiresAt());
    }

    private ReadPrivateRoomPort.PrivateRoomSource requireRoom(String code) {
        return readPort.findByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Private room not found: " + code
                ));
    }

    private BranchRef requireBranch(
            String branchCode,
            ReadPrivateRoomPort.PrivateRoomSource room
    ) {
        BranchRef branch = branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + branchCode
                ));
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        if (room.branchId() != branch.id()) {
            throw DomainException.validation(
                    "Private room " + room.code() + " does not belong to branch " + branch.code()
            );
        }
        return branch;
    }

    private BookingScheduleRef requireBooking(String bookingCode) {
        return bookingDirectory.findScheduleByCode(bookingCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Created booking could not be reloaded: " + bookingCode
                ));
    }

    private ReadPrivateRoomPort.PrivateRoomBookingSource requireOwnedBooking(long bookingId) {
        return readPort.findBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.notFound(
                        "Created private-room booking could not be reloaded"
                ));
    }

    private void recordCreated(
            long privateRoomBookingId,
            String bookingCode,
            String privateRoomCode,
            PrivateRoomPricingQuote quote,
            OffsetDateTime createdAt
    ) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("bookingCode", bookingCode);
        payload.put("privateRoomCode", privateRoomCode);
        payload.put("quotaMinutes", quote.quotaMinutes());
        payload.put("paidMinutes", quote.paidMinutes());
        payload.put("paidAmount", quote.paidAmount());
        payload.put("currency", quote.currency());
        payload.put("createdAt", createdAt.toString());
        outboxRecorder.record(
                "private_room_booking",
                privateRoomBookingId,
                "PrivateRoomBookingCreated",
                payload
        );
    }

    private record CreatedBooking(
            long bookingId,
            String bookingCode,
            OffsetDateTime holdExpiresAt
    ) {
    }
}
