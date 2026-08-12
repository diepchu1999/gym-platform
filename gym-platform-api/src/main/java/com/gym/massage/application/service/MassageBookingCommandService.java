package com.gym.massage.application.service;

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
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.massage.application.command.CreateMassageBookingCommand;
import com.gym.massage.application.port.in.CreateMassageBookingUseCase;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.view.MassageBookingDetail;
import com.gym.massage.domain.MassageAvailabilityWindow;
import com.gym.massage.domain.MassageBookingPeriod;
import com.gym.massage.domain.MassageQuotaWeek;
import com.gym.massage.domain.MassageRoomStatus;
import com.gym.massage.domain.MassageRoomStatusPolicy;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.membership.api.MassageEntitlementDirectory;
import com.gym.membership.api.MassageEntitlementRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
class MassageBookingCommandService implements CreateMassageBookingUseCase {
    private static final String BOOKING_TYPE = "MASSAGE";
    private static final String ROOM_RESOURCE = "MASSAGE_ROOM";
    private static final String STAFF_RESOURCE = "MASSAGE_STAFF";
    private static final String QUOTA_TYPE = "MASSAGE_FREE";

    private final ReadMassagePort readPort;
    private final WriteMassagePort writePort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final StaffDirectory staffDirectory;
    private final RoleDirectory roleDirectory;
    private final MassageEntitlementDirectory entitlementDirectory;
    private final BookingProvisioning bookingProvisioning;
    private final BookingDirectory bookingDirectory;
    private final BranchAuthorizationService authorizationService;
    private final MassageBookingAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassageBookingCommandService(
            ReadMassagePort readPort,
            WriteMassagePort writePort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            StaffDirectory staffDirectory,
            RoleDirectory roleDirectory,
            MassageEntitlementDirectory entitlementDirectory,
            BookingProvisioning bookingProvisioning,
            BookingDirectory bookingDirectory,
            BranchAuthorizationService authorizationService,
            MassageBookingAssembler assembler,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.staffDirectory = staffDirectory;
        this.roleDirectory = roleDirectory;
        this.entitlementDirectory = entitlementDirectory;
        this.bookingProvisioning = bookingProvisioning;
        this.bookingDirectory = bookingDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MassageBookingDetail handle(CreateMassageBookingCommand command) {
        ReadMassagePort.MassageServiceSource service = requireActiveService(
                command.serviceCode()
        );
        ReadMassagePort.MassageRoomSource room = requireRoom(command.roomCode());
        BranchRef branch = requireBranch(command.branchCode(), room);
        StaffPrincipalRef actor = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.BOOKING_MANAGE
        );
        MassageRoomStatus roomStatus = writePort.lockRoom(room.id())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage room was concurrently removed: " + room.code()
                ));
        if (MassageRoomStatusPolicy.blocksFutureBooking(roomStatus)) {
            throw DomainException.validation(
                    "Massage room cannot be booked while status is " + roomStatus
            );
        }
        MemberRef member = requireActiveMember(command.memberCode());
        StaffRef massageStaff = requireMassageStaff(
                command.massageStaffEmployeeCode(),
                branch.id()
        );
        MassageBookingPeriod period = MassageBookingPeriod.forService(
                command.startTime(),
                service.durationMinutes()
        );
        requireAvailability(massageStaff.id(), branch.id(), period);

        MassageEntitlementRef entitlement = entitlementDirectory.findMassageEntitlement(
                member.id(),
                period.startTime()
        );
        LocalDate weekStart = MassageQuotaWeek.fromBookingStart(period.startTime());
        boolean recoveryCreditExpected = readPort.existsAvailableRecoveryCredit(
                member.id(),
                period.startTime()
        );
        boolean expectedFree = expectsFreeQuota(
                member.id(),
                weekStart,
                entitlement,
                recoveryCreditExpected
        );
        WriteMassagePort.WeeklyUsageBalance usage = entitlement.vip()
                ? writePort.upsertWeeklyUsage(
                        member.id(),
                        weekStart,
                        entitlement.freeSessionsPerWeek()
                )
                : null;

        CreatedBooking created = expectedFree
                ? createFreeBooking(
                        member,
                        branch,
                        service,
                        room,
                        massageStaff,
                        period,
                        actor,
                        usage,
                        entitlement,
                        recoveryCreditExpected
                )
                : createPaidBooking(
                        member,
                        branch,
                        service,
                        room,
                        massageStaff,
                        period,
                        actor
                );
        WriteMassagePort.InsertedMassageBooking inserted = writePort.insertBooking(
                new WriteMassagePort.NewMassageBooking(
                        created.bookingId(),
                        service.id(),
                        room.id(),
                        massageStaff.id(),
                        created.freeQuotaUsed(),
                        created.paidAmount(),
                        created.weeklyUsageId(),
                        created.recoveryCreditId(),
                        created.sourceVipMembershipId(),
                        created.sourceVipValidTo(),
                        service.currency()
                )
        );
        recordCreated(
                inserted.id(),
                created.bookingCode(),
                service.code(),
                room.code(),
                massageStaff.employeeCode(),
                created,
                OffsetDateTime.now(clock)
        );
        return assembler.toDetail(
                requireBooking(created.bookingCode()),
                requireOwnedBooking(created.bookingId())
        );
    }

    private boolean expectsFreeQuota(
            long memberId,
            LocalDate weekStart,
            MassageEntitlementRef entitlement,
            boolean recoveryCreditExpected
    ) {
        if (recoveryCreditExpected) {
            return true;
        }
        if (!entitlement.vip() || entitlement.freeSessionsPerWeek() <= 0) {
            return false;
        }
        return readPort.findWeeklyUsage(memberId, weekStart)
                .map(usage -> usage.freeUsedCount() < Math.max(
                        usage.totalFreeCount(),
                        entitlement.freeSessionsPerWeek()
                ))
                .orElse(true);
    }

    private CreatedBooking createFreeBooking(
            MemberRef member,
            BranchRef branch,
            ReadMassagePort.MassageServiceSource service,
            ReadMassagePort.MassageRoomSource room,
            StaffRef massageStaff,
            MassageBookingPeriod period,
            StaffPrincipalRef actor,
            WriteMassagePort.WeeklyUsageBalance usage,
            MassageEntitlementRef entitlement,
            boolean recoveryCreditExpected
    ) {
        WriteMassagePort.WeeklyUsageBalance requiredUsage = null;
        if (!recoveryCreditExpected) {
            requiredUsage = requireUsage(usage, service);
            consumeWeeklyQuota(requiredUsage, service);
        }
        BookingRef booking = bookingProvisioning.createConfirmedWithEntitlement(
                new ConfirmedBookingRequest(
                        BOOKING_TYPE,
                        member.id(),
                        branch.id(),
                        period.startTime(),
                        period.endTime(),
                        resources(room.id(), massageStaff.id()),
                        QUOTA_TYPE,
                        BigDecimal.ONE,
                        actor.id()
                )
        );
        OffsetDateTime now = OffsetDateTime.now(clock);
        java.util.Optional<WriteMassagePort.ConsumedRecoveryCredit> credit =
                writePort.consumeRecoveryCredit(
                        member.id(),
                        booking.id(),
                        period.startTime(),
                        now
                );
        if (credit.isPresent()) {
            WriteMassagePort.ConsumedRecoveryCredit consumed = credit.get();
            return new CreatedBooking(
                    booking.id(),
                    booking.code(),
                    true,
                    BigDecimal.ZERO,
                    null,
                    consumed.id(),
                    consumed.sourceVipMembershipId(),
                    consumed.sourceVipValidTo()
            );
        }
        if (requiredUsage == null) {
            requiredUsage = requireUsage(usage, service);
            consumeWeeklyQuota(requiredUsage, service);
        }
        return new CreatedBooking(
                booking.id(),
                booking.code(),
                true,
                BigDecimal.ZERO,
                requiredUsage.id(),
                null,
                entitlement.sourceMembershipId(),
                entitlement.sourceMembershipValidTo()
        );
    }

    private void consumeWeeklyQuota(
            WriteMassagePort.WeeklyUsageBalance usage,
            ReadMassagePort.MassageServiceSource service
    ) {
        if (writePort.consumeFreeQuota(usage.id()) != 0) {
            return;
        }
        WriteMassagePort.WeeklyUsageBalance current = writePort.lockWeeklyUsage(usage.id())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage weekly quota disappeared during booking"
                ));
        throw DomainException.conflict(
                "Massage free quota changed concurrently; "
                        + current.remaining()
                        + " free sessions remain for week "
                        + current.weekStart()
                        + ". Retry will cost "
                        + service.price().toPlainString()
                        + " "
                        + service.currency()
                        + " for service "
                        + service.name()
                        + " ("
                        + service.code()
                        + ")"
        );
    }

    private CreatedBooking createPaidBooking(
            MemberRef member,
            BranchRef branch,
            ReadMassagePort.MassageServiceSource service,
            ReadMassagePort.MassageRoomSource room,
            StaffRef massageStaff,
            MassageBookingPeriod period,
            StaffPrincipalRef actor
    ) {
        if (service.price().signum() <= 0) {
            throw DomainException.validation(
                    "Massage service price must be greater than zero when payment is required"
            );
        }
        PendingBookingRef booking = bookingProvisioning.createPendingPayment(
                new PendingPaymentBookingRequest(
                        BOOKING_TYPE,
                        member.id(),
                        branch.id(),
                        period.startTime(),
                        period.endTime(),
                        resources(room.id(), massageStaff.id()),
                        null,
                        null,
                        actor.id()
                )
        );
        return new CreatedBooking(
                booking.id(),
                booking.code(),
                false,
                service.price(),
                null,
                null,
                null,
                null
        );
    }

    private WriteMassagePort.WeeklyUsageBalance requireUsage(
            WriteMassagePort.WeeklyUsageBalance usage,
            ReadMassagePort.MassageServiceSource service
    ) {
        if (usage == null) {
            throw DomainException.conflict(
                    "Massage free quota is unavailable. Retry will cost "
                            + service.price().toPlainString()
                            + " "
                            + service.currency()
                            + " for service "
                            + service.name()
            );
        }
        return usage;
    }

    private ReadMassagePort.MassageServiceSource requireActiveService(String code) {
        ReadMassagePort.MassageServiceSource service = readPort.findServiceByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "serviceCode not found: " + code
                ));
        if (!service.active()) {
            throw DomainException.validation("Massage service is inactive: " + code);
        }
        return service;
    }

    private ReadMassagePort.MassageRoomSource requireRoom(String code) {
        return readPort.findRoomByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "roomCode not found: " + code
                ));
    }

    private BranchRef requireBranch(
            String branchCode,
            ReadMassagePort.MassageRoomSource room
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
                    "Massage room " + room.code() + " does not belong to branch "
                            + branch.code()
            );
        }
        return branch;
    }

    private MemberRef requireActiveMember(String code) {
        MemberRef member = memberDirectory.findRefByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + code
                ));
        if (!"ACTIVE".equals(member.status().name())) {
            throw DomainException.validation(
                    "Member is not eligible for massage booking (status="
                            + member.status()
                            + ")"
            );
        }
        return member;
    }

    private StaffRef requireMassageStaff(String employeeCode, long branchId) {
        RoleRef role = roleDirectory.findRefByCode(STAFF_RESOURCE)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + STAFF_RESOURCE
                ));
        return staffDirectory.findActiveAssignedByEmployeeCode(
                        employeeCode,
                        branchId,
                        role.id()
                )
                .orElseThrow(() -> DomainException.validation(
                        "Staff is not active with MASSAGE_STAFF assignment at branch: "
                                + employeeCode
                ));
    }

    private void requireAvailability(
            long staffId,
            long branchId,
            MassageBookingPeriod period
    ) {
        period.requireCoveredBy(readPort.listStaffAvailability(staffId, branchId)
                .stream()
                .map(source -> new MassageAvailabilityWindow(
                        source.dayOfWeek(),
                        source.startTime(),
                        source.endTime()
                ))
                .toList());
    }

    private static List<BookingResourceRef> resources(long roomId, long staffId) {
        return List.of(
                new BookingResourceRef(ROOM_RESOURCE, roomId),
                new BookingResourceRef(STAFF_RESOURCE, staffId)
        );
    }

    private BookingScheduleRef requireBooking(String code) {
        return bookingDirectory.findScheduleByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Created massage booking could not be reloaded: " + code
                ));
    }

    private ReadMassagePort.MassageBookingSource requireOwnedBooking(long bookingId) {
        return readPort.findBookingByBookingId(bookingId)
                .orElseThrow(() -> DomainException.notFound(
                        "Created massage booking could not be reloaded"
                ));
    }

    private void recordCreated(
            long id,
            String bookingCode,
            String serviceCode,
            String roomCode,
            String employeeCode,
            CreatedBooking created,
            OffsetDateTime createdAt
    ) {
        outboxRecorder.record(
                "massage_booking",
                id,
                "MassageBookingCreated",
                Map.of(
                        "eventVersion", 1,
                        "bookingCode", bookingCode,
                        "massageServiceCode", serviceCode,
                        "massageRoomCode", roomCode,
                        "massageStaffEmployeeCode", employeeCode,
                        "freeQuotaUsed", created.freeQuotaUsed(),
                        "paidAmount", created.paidAmount(),
                        "createdAt", createdAt.toString()
                )
        );
    }

    private record CreatedBooking(
            long bookingId,
            String bookingCode,
            boolean freeQuotaUsed,
            BigDecimal paidAmount,
            Long weeklyUsageId,
            Long recoveryCreditId,
            Long sourceVipMembershipId,
            OffsetDateTime sourceVipValidTo
    ) {
    }
}
