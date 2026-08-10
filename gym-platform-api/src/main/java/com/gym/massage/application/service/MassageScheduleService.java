package com.gym.massage.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.massage.application.command.ReplaceMassageStaffAvailabilityCommand;
import com.gym.massage.application.port.in.ManageMassageStaffAvailabilityUseCase;
import com.gym.massage.application.port.in.QueryMassageScheduleUseCase;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.massage.application.query.GetMassageCalendarQuery;
import com.gym.massage.application.query.GetMassageStaffAvailabilityQuery;
import com.gym.massage.application.view.MassageCalendarItem;
import com.gym.massage.application.view.MassageStaffAvailabilityDetail;
import com.gym.massage.domain.MassageAvailabilityWindow;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Service
class MassageScheduleService implements ManageMassageStaffAvailabilityUseCase,
        QueryMassageScheduleUseCase {
    private static final String MASSAGE_STAFF = "MASSAGE_STAFF";
    private static final String MASSAGE = "MASSAGE";
    private static final String MASSAGE_ROOM = "MASSAGE_ROOM";

    private final ReadMassagePort readPort;
    private final WriteMassagePort writePort;
    private final BookingDirectory bookingDirectory;
    private final BranchDirectory branchDirectory;
    private final StaffDirectory staffDirectory;
    private final RoleDirectory roleDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    MassageScheduleService(
            ReadMassagePort readPort,
            WriteMassagePort writePort,
            BookingDirectory bookingDirectory,
            BranchDirectory branchDirectory,
            StaffDirectory staffDirectory,
            RoleDirectory roleDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.bookingDirectory = bookingDirectory;
        this.branchDirectory = branchDirectory;
        this.staffDirectory = staffDirectory;
        this.roleDirectory = roleDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MassageStaffAvailabilityDetail replace(
            ReplaceMassageStaffAvailabilityCommand command
    ) {
        BranchRef branch = requireActiveBranch(command.branchCode());
        authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.MASSAGE_SCHEDULE_MANAGE
        );
        StaffRef staff = requireMassageStaff(command.employeeCode(), branch.id());
        writePort.lockAvailabilitySchedule(staff.id(), branch.id());
        writePort.replaceStaffAvailability(
                staff.id(),
                branch.id(),
                command.availability()
        );
        outboxRecorder.record(
                "massage_staff_availability",
                staff.id(),
                "MassageStaffAvailabilityReplaced",
                Map.of(
                        "eventVersion", 1,
                        "employeeCode", staff.employeeCode(),
                        "branchCode", branch.code(),
                        "availabilityWindowCount", command.availability().size(),
                        "businessTimeZone", MassageAvailabilityWindow.BUSINESS_TIME_ZONE.getId(),
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
        return availability(staff, branch);
    }

    @Override
    @Transactional(readOnly = true)
    public MassageStaffAvailabilityDetail getAvailability(
            GetMassageStaffAvailabilityQuery query
    ) {
        BranchRef branch = requireBranch(query.branchCode());
        requireView(query.keycloakUserId(), branch.code());
        return availability(requireMassageStaff(query.employeeCode(), branch.id()), branch);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MassageCalendarItem> roomCalendar(GetMassageCalendarQuery query) {
        ReadMassagePort.MassageRoomSource room = readPort.findRoomByCode(query.resourceCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Massage room not found: " + query.resourceCode()
                ));
        BranchRef branch = branchDirectory.findRefById(room.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage-room branch no longer exists: " + room.code()
                ));
        requireView(query.keycloakUserId(), branch.code());
        return calendar(branch.id(), MASSAGE_ROOM, room.id(), query);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MassageCalendarItem> staffCalendar(GetMassageCalendarQuery query) {
        BranchRef branch = requireBranch(query.branchCode());
        requireView(query.keycloakUserId(), branch.code());
        StaffRef staff = requireMassageStaff(query.resourceCode(), branch.id());
        return calendar(branch.id(), MASSAGE_STAFF, staff.id(), query);
    }

    private List<MassageCalendarItem> calendar(
            long branchId,
            String resourceType,
            long resourceId,
            GetMassageCalendarQuery query
    ) {
        return bookingDirectory.findSchedulesForResource(
                        branchId,
                        MASSAGE,
                        resourceType,
                        resourceId,
                        query.fromTime(),
                        query.toTime()
                )
                .stream()
                .map(booking -> new MassageCalendarItem(
                        booking.code(),
                        booking.status(),
                        booking.startTime(),
                        booking.endTime()
                ))
                .toList();
    }

    private MassageStaffAvailabilityDetail availability(StaffRef staff, BranchRef branch) {
        return new MassageStaffAvailabilityDetail(
                staff.employeeCode(),
                staff.fullName(),
                branch.code(),
                MassageAvailabilityWindow.BUSINESS_TIME_ZONE.getId(),
                readPort.listStaffAvailability(staff.id(), branch.id())
                        .stream()
                        .map(source -> new MassageStaffAvailabilityDetail.Window(
                                source.dayOfWeek(),
                                source.startTime(),
                                source.endTime()
                        ))
                        .toList()
        );
    }

    private StaffRef requireMassageStaff(String employeeCode, long branchId) {
        RoleRef role = roleDirectory.findRefByCode(MASSAGE_STAFF)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + MASSAGE_STAFF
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

    private BranchRef requireActiveBranch(String code) {
        BranchRef branch = requireBranch(code);
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        return branch;
    }

    private BranchRef requireBranch(String code) {
        return branchDirectory.findRefByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + code
                ));
    }

    private void requireView(String keycloakUserId, String branchCode) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branchCode,
                SecurityPermission.MASSAGE_VIEW
        );
    }
}
