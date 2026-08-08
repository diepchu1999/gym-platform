package com.gym.equipment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.equipment.application.command.ReportEquipmentIssueCommand;
import com.gym.equipment.application.port.in.ReportEquipmentIssueUseCase;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.port.out.WriteEquipmentPort;
import com.gym.equipment.application.view.MaintenanceTicketDetail;
import com.gym.equipment.domain.EquipmentStatusPolicy;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class EquipmentIssueCommandService implements ReportEquipmentIssueUseCase {
    private final ReadEquipmentPort readPort;
    private final WriteEquipmentPort writePort;
    private final EquipmentAccess access;
    private final MemberDirectory memberDirectory;
    private final EquipmentViewAssembler assembler;
    private final MaintenanceActivityRecorder activityRecorder;

    EquipmentIssueCommandService(
            ReadEquipmentPort readPort,
            WriteEquipmentPort writePort,
            EquipmentAccess access,
            MemberDirectory memberDirectory,
            EquipmentViewAssembler assembler,
            MaintenanceActivityRecorder activityRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.access = access;
        this.memberDirectory = memberDirectory;
        this.assembler = assembler;
        this.activityRecorder = activityRecorder;
    }

    @Override
    @Transactional
    public MaintenanceTicketDetail report(ReportEquipmentIssueCommand command) {
        ReadEquipmentPort.EquipmentAssetSource asset = requireAsset(command.assetCode());
        BranchRef branch = access.requireBranchById(asset.branchId());
        EquipmentAccess.ManagedBranch managed = access.requireReport(
                command.keycloakUserId(),
                branch.code()
        );
        EquipmentStatusPolicy.requireCanReportIssue(asset.status());
        long reporterId = reporterId(command, managed);
        if (writePort.markBroken(asset.assetCode(), asset.status()) == 0) {
            throw DomainException.conflict(
                    "Equipment status changed while reporting issue: " + asset.assetCode()
            );
        }
        WriteEquipmentPort.InsertedResource ticket = writePort.createTicket(
                new WriteEquipmentPort.NewMaintenanceTicket(
                        asset.id(),
                        asset.branchId(),
                        command.reporterType(),
                        reporterId,
                        managed.actor().id(),
                        command.issueDescription(),
                        command.imageKey(),
                        command.priority()
                )
        );
        activityRecorder.record(
                asset.id(),
                asset.assetCode(),
                ticket.id(),
                ticket.code(),
                "ISSUE_REPORTED",
                command.issueDescription(),
                null,
                managed.actor()
        );
        return assembler.tickets(List.of(requireTicket(ticket.code()))).getFirst();
    }

    private long reporterId(
            ReportEquipmentIssueCommand command,
            EquipmentAccess.ManagedBranch managed
    ) {
        if (command.reporterType() == MaintenanceReporterType.STAFF) {
            return managed.actor().id();
        }
        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + command.memberCode()
                ));
        return member.id();
    }

    private ReadEquipmentPort.EquipmentAssetSource requireAsset(String assetCode) {
        return readPort.findAssetByCode(assetCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Equipment asset not found: " + assetCode
                ));
    }

    private ReadEquipmentPort.MaintenanceTicketSource requireTicket(String ticketCode) {
        return readPort.findTicketByCode(ticketCode)
                .orElseThrow(() -> DomainException.conflict(
                        "Created maintenance ticket could not be reloaded: " + ticketCode
                ));
    }
}
