package com.gym.equipment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.equipment.application.command.ReportEquipmentIssueCommand;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.port.out.WriteEquipmentPort;
import com.gym.equipment.application.view.MaintenanceTicketDetail;
import com.gym.equipment.domain.EquipmentStatus;
import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.equipment.domain.MaintenanceTicketStatus;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EquipmentIssueCommandServiceTests {
    @Test
    void memberReportStoresMemberAsReporterAndCurrentStaffAsDataEntryActor() {
        BranchRef branch = new BranchRef(2L, "HCM-Q1", "District 1", true);
        StaffPrincipalRef actor = new StaffPrincipalRef(
                12L,
                30L,
                "STF-000012",
                "Receptionist"
        );
        MemberRef member = new MemberRef(
                21L,
                "MEM-000021",
                "Member One",
                "0900000000",
                branch.id(),
                MemberStatus.ACTIVE
        );
        ReadEquipmentPort readPort = mock(ReadEquipmentPort.class);
        WriteEquipmentPort writePort = mock(WriteEquipmentPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
        MemberDirectory members = mock(MemberDirectory.class);
        EquipmentViewAssembler assembler = mock(EquipmentViewAssembler.class);
        MaintenanceActivityRecorder activity = mock(MaintenanceActivityRecorder.class);
        EquipmentAccess access = new EquipmentAccess(
                branches,
                mock(BranchRoomDirectory.class),
                authorization
        );
        EquipmentIssueCommandService service = new EquipmentIssueCommandService(
                readPort,
                writePort,
                access,
                members,
                assembler,
                activity
        );
        ReadEquipmentPort.EquipmentAssetSource asset = asset(branch.id());
        ReadEquipmentPort.MaintenanceTicketSource ticket = ticket(
                asset,
                member.id(),
                actor.id()
        );
        MaintenanceTicketDetail detail = mock(MaintenanceTicketDetail.class);
        when(readPort.findAssetByCode(asset.assetCode())).thenReturn(Optional.of(asset));
        when(branches.findRefById(branch.id())).thenReturn(Optional.of(branch));
        when(branches.findRefByCode(branch.code())).thenReturn(Optional.of(branch));
        when(authorization.requireBranchPermission(any(), any(), any()))
                .thenReturn(actor);
        when(members.findRefByCode(member.code())).thenReturn(Optional.of(member));
        when(writePort.markBroken(asset.assetCode(), asset.status())).thenReturn(1);
        when(writePort.createTicket(any())).thenReturn(
                new WriteEquipmentPort.InsertedResource(ticket.id(), ticket.ticketCode())
        );
        when(readPort.findTicketByCode(ticket.ticketCode())).thenReturn(Optional.of(ticket));
        when(assembler.tickets(any())).thenReturn(List.of(detail));

        service.report(ReportEquipmentIssueCommand.byMember(
                asset.assetCode(),
                member.code(),
                "Treadmill belt stopped",
                "HIGH",
                "equipment/issues/photo-1.jpg",
                "keycloak-sub"
        ));

        ArgumentCaptor<WriteEquipmentPort.NewMaintenanceTicket> captured =
                ArgumentCaptor.forClass(WriteEquipmentPort.NewMaintenanceTicket.class);
        verify(writePort).createTicket(captured.capture());
        assertEquals(MaintenanceReporterType.MEMBER, captured.getValue().reporterType());
        assertEquals(member.id(), captured.getValue().reportedBy());
        assertEquals(actor.id(), captured.getValue().enteredByStaffId());
    }

    private static ReadEquipmentPort.EquipmentAssetSource asset(long branchId) {
        return new ReadEquipmentPort.EquipmentAssetSource(
                7L,
                "EQA-000007",
                "Treadmill",
                "CARDIO",
                branchId,
                null,
                "Floor 1",
                EquipmentStatus.ACTIVE,
                null,
                null,
                null,
                "QR-EQA-7",
                null,
                null
        );
    }

    private static ReadEquipmentPort.MaintenanceTicketSource ticket(
            ReadEquipmentPort.EquipmentAssetSource asset,
            long memberId,
            long enteredByStaffId
    ) {
        return new ReadEquipmentPort.MaintenanceTicketSource(
                8L,
                "MTK-000008",
                asset.id(),
                asset.assetCode(),
                asset.name(),
                asset.branchId(),
                MaintenanceReporterType.MEMBER,
                memberId,
                enteredByStaffId,
                null,
                "Treadmill belt stopped",
                "equipment/issues/photo-1.jpg",
                MaintenanceTicketStatus.NEW,
                MaintenancePriority.HIGH,
                null,
                null,
                null,
                null,
                null,
                EquipmentStatus.BROKEN
        );
    }
}
