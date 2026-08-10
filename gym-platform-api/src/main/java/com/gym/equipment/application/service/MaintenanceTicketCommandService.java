package com.gym.equipment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.equipment.application.command.AssignMaintenanceTicketCommand;
import com.gym.equipment.application.command.MaintenanceTicketActionCommand;
import com.gym.equipment.application.command.ResolveMaintenanceTicketCommand;
import com.gym.equipment.application.port.in.ManageMaintenanceTicketUseCase;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.port.out.WriteEquipmentPort;
import com.gym.equipment.application.view.MaintenanceTicketDetail;
import com.gym.equipment.domain.EquipmentStatus;
import com.gym.equipment.domain.EquipmentStatusPolicy;
import com.gym.equipment.domain.MaintenanceTicketStatus;
import com.gym.equipment.domain.MaintenanceTicketTransitionPolicy;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Service
class MaintenanceTicketCommandService implements ManageMaintenanceTicketUseCase {
    private static final String MAINTENANCE_STAFF_ROLE = "MAINTENANCE_STAFF";

    private final ReadEquipmentPort readPort;
    private final WriteEquipmentPort writePort;
    private final EquipmentAccess access;
    private final StaffDirectory staffDirectory;
    private final RoleDirectory roleDirectory;
    private final EquipmentViewAssembler assembler;
    private final MaintenanceActivityRecorder activityRecorder;
    private final Clock clock;

    MaintenanceTicketCommandService(
            ReadEquipmentPort readPort,
            WriteEquipmentPort writePort,
            EquipmentAccess access,
            StaffDirectory staffDirectory,
            RoleDirectory roleDirectory,
            EquipmentViewAssembler assembler,
            MaintenanceActivityRecorder activityRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.access = access;
        this.staffDirectory = staffDirectory;
        this.roleDirectory = roleDirectory;
        this.assembler = assembler;
        this.activityRecorder = activityRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public MaintenanceTicketDetail assign(AssignMaintenanceTicketCommand command) {
        Context context = context(command.ticketCode(), command.keycloakUserId());
        requireTransition(context.ticket(), MaintenanceTicketStatus.ASSIGNED);
        RoleRef role = roleDirectory.findRefByCode(MAINTENANCE_STAFF_ROLE)
                .orElseThrow(() -> DomainException.conflict(
                        "Required role is missing: " + MAINTENANCE_STAFF_ROLE
                ));
        StaffRef assignee = staffDirectory.findActiveAssignedByEmployeeCode(
                command.assigneeEmployeeCode(),
                context.branch().id(),
                role.id()
        ).orElseThrow(() -> DomainException.validation(
                "assigneeEmployeeCode must identify an active MAINTENANCE_STAFF "
                        + "assigned to branch " + context.branch().code()
        ));
        if (writePort.assignTicket(context.ticket().ticketCode(), assignee.id()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        record(context, "TICKET_ASSIGNED", command.note(), null);
        return reload(context.ticket().ticketCode());
    }

    @Override
    @Transactional
    public MaintenanceTicketDetail start(MaintenanceTicketActionCommand command) {
        Context context = context(command.ticketCode(), command.keycloakUserId());
        requireTransition(context.ticket(), MaintenanceTicketStatus.IN_PROGRESS);
        EquipmentStatusPolicy.requireCanStartMaintenance(
                context.ticket().equipmentStatus()
        );
        if (writePort.startTicket(context.ticket().ticketCode()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        if (writePort.markUnderMaintenance(
                context.ticket().assetCode(),
                context.ticket().equipmentStatus()
        ) == 0) {
            throw DomainException.conflict(
                    "Equipment status changed before maintenance could start: "
                            + context.ticket().assetCode()
            );
        }
        record(context, "MAINTENANCE_STARTED", command.note(), null);
        return reload(context.ticket().ticketCode());
    }

    @Override
    @Transactional
    public MaintenanceTicketDetail waitForCustomer(
            MaintenanceTicketActionCommand command
    ) {
        Context context = context(command.ticketCode(), command.keycloakUserId());
        requireTransition(context.ticket(), MaintenanceTicketStatus.WAITING_CUSTOMER);
        if (writePort.waitForCustomer(context.ticket().ticketCode()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        record(context, "WAITING_FOR_CUSTOMER", command.note(), null);
        return reload(context.ticket().ticketCode());
    }

    @Override
    @Transactional
    public MaintenanceTicketDetail resolve(ResolveMaintenanceTicketCommand command) {
        Context context = context(command.ticketCode(), command.keycloakUserId());
        requireTransition(context.ticket(), MaintenanceTicketStatus.RESOLVED);
        EquipmentStatusPolicy.requireResolutionStatus(command.resolvedEquipmentStatus());
        if (context.ticket().equipmentStatus() != EquipmentStatus.UNDER_MAINTENANCE) {
            throw DomainException.conflict(
                    "Equipment must be UNDER_MAINTENANCE before resolution: "
                            + context.ticket().assetCode()
            );
        }
        if (writePort.resolveTicket(
                context.ticket().ticketCode(),
                command.resolution(),
                command.cost(),
                OffsetDateTime.now(clock)
        ) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        if (writePort.markResolved(
                context.ticket().assetCode(),
                command.resolvedEquipmentStatus(),
                EquipmentStatus.UNDER_MAINTENANCE
        ) == 0) {
            throw DomainException.conflict(
                    "Equipment status changed before resolution could complete: "
                            + context.ticket().assetCode()
            );
        }
        record(context, "MAINTENANCE_RESOLVED", command.note(), command.cost());
        return reload(context.ticket().ticketCode());
    }

    @Override
    @Transactional
    public MaintenanceTicketDetail close(MaintenanceTicketActionCommand command) {
        Context context = context(command.ticketCode(), command.keycloakUserId());
        requireTransition(context.ticket(), MaintenanceTicketStatus.CLOSED);
        if (writePort.closeTicket(context.ticket().ticketCode()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        record(context, "TICKET_CLOSED", command.note(), null);
        return reload(context.ticket().ticketCode());
    }

    private Context context(String ticketCode, String keycloakUserId) {
        ReadEquipmentPort.MaintenanceTicketSource ticket = requireTicket(ticketCode);
        BranchRef branch = access.requireBranchById(ticket.branchId());
        EquipmentAccess.ManagedBranch managed = access.requireManage(
                keycloakUserId,
                branch.code()
        );
        return new Context(ticket, branch, managed);
    }

    private void record(
            Context context,
            String action,
            String note,
            java.math.BigDecimal cost
    ) {
        activityRecorder.record(
                context.ticket().equipmentId(),
                context.ticket().assetCode(),
                context.ticket().id(),
                context.ticket().ticketCode(),
                action,
                note,
                cost,
                context.managed().actor()
        );
    }

    private MaintenanceTicketDetail reload(String ticketCode) {
        return assembler.tickets(List.of(requireTicket(ticketCode))).getFirst();
    }

    private ReadEquipmentPort.MaintenanceTicketSource requireTicket(String ticketCode) {
        return readPort.findTicketByCode(ticketCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Maintenance ticket not found: " + ticketCode
                ));
    }

    private static void requireTransition(
            ReadEquipmentPort.MaintenanceTicketSource ticket,
            MaintenanceTicketStatus target
    ) {
        MaintenanceTicketTransitionPolicy.requireTransition(ticket.status(), target);
    }

    private static DomainException concurrentlyModified(
            ReadEquipmentPort.MaintenanceTicketSource ticket
    ) {
        return DomainException.conflict(
                "Maintenance ticket was concurrently modified or already processed: "
                        + ticket.ticketCode()
        );
    }

    private record Context(
            ReadEquipmentPort.MaintenanceTicketSource ticket,
            BranchRef branch,
            EquipmentAccess.ManagedBranch managed
    ) {
    }
}
