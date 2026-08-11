package com.gym.crm.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.crm.application.command.ConvertLeadCommand;
import com.gym.crm.application.command.CreateLeadCommand;
import com.gym.crm.application.command.LeadActionCommand;
import com.gym.crm.application.port.in.ManageLeadUseCase;
import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.application.port.out.WriteCrmPort;
import com.gym.crm.application.view.LeadDetail;
import com.gym.crm.domain.LeadStatus;
import com.gym.crm.domain.LeadTransitionPolicy;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

@Service
class LeadCommandService implements ManageLeadUseCase {
    private final ReadCrmPort readPort;
    private final WriteCrmPort writePort;
    private final CrmAccess access;
    private final CrmViewAssembler assembler;
    private final MemberDirectory memberDirectory;
    private final AuditRecorder auditRecorder;

    LeadCommandService(
            ReadCrmPort readPort,
            WriteCrmPort writePort,
            CrmAccess access,
            CrmViewAssembler assembler,
            MemberDirectory memberDirectory,
            AuditRecorder auditRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.access = access;
        this.assembler = assembler;
        this.memberDirectory = memberDirectory;
        this.auditRecorder = auditRecorder;
    }

    @Override
    @Transactional
    public LeadDetail create(CreateLeadCommand command) {
        CrmAccess.ManagedBranch managed = access.requireLeadManage(
                command.keycloakUserId(), command.branchCode()
        );
        StaffRef assignee = access.optionalAssignee(
                command.assigneeEmployeeCode(), managed.branch()
        );
        WriteCrmPort.InsertedResource inserted = writePort.createLead(new WriteCrmPort.NewLead(
                managed.branch().id(), command.fullName(), command.phone(), command.email(),
                command.source(), command.interestedService(),
                assignee == null ? null : assignee.id(), command.nextFollowUpAt()
        ));
        return reload(inserted.code());
    }

    @Override
    @Transactional
    public LeadDetail markContacted(LeadActionCommand command) {
        return transition(command, LeadStatus.CONTACTED, writePort::markLeadContacted);
    }

    @Override
    @Transactional
    public LeadDetail markInterested(LeadActionCommand command) {
        return transition(command, LeadStatus.INTERESTED, writePort::markLeadInterested);
    }

    @Override
    @Transactional
    public LeadDetail markVisited(LeadActionCommand command) {
        return transition(command, LeadStatus.VISITED, writePort::markLeadVisited);
    }

    @Override
    @Transactional
    public LeadDetail markTrialRegistered(LeadActionCommand command) {
        return transition(
                command,
                LeadStatus.TRIAL_REGISTERED,
                writePort::markLeadTrialRegistered
        );
    }

    @Override
    @Transactional
    public LeadDetail convert(ConvertLeadCommand command) {
        LeadContext context = context(command.leadCode(), command.keycloakUserId());
        LeadTransitionPolicy.requireTransition(context.lead().status(), LeadStatus.CONVERTED);
        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found: " + command.memberCode()
                ));
        if (writePort.convertLead(context.lead().code(), member.id()) == 0) {
            throw concurrentlyModified(context.lead());
        }
        auditRecorder.record(AuditRecord.staffAction(
                context.managed().actor(),
                "CRM_LEAD_CONVERTED",
                "CRM_LEAD",
                context.lead().id(),
                context.lead().code(),
                context.managed().branch().id(),
                new LeadAuditSnapshot(context.lead().status(), null),
                new LeadAuditSnapshot(LeadStatus.CONVERTED, member.code())
        ));
        return reload(context.lead().code());
    }

    @Override
    @Transactional
    public LeadDetail markLost(LeadActionCommand command) {
        return transition(command, LeadStatus.LOST, writePort::markLeadLost);
    }

    private LeadDetail transition(
            LeadActionCommand command,
            LeadStatus target,
            Function<String, Integer> update
    ) {
        LeadContext context = context(command.leadCode(), command.keycloakUserId());
        LeadTransitionPolicy.requireTransition(context.lead().status(), target);
        if (update.apply(context.lead().code()) == 0) {
            throw concurrentlyModified(context.lead());
        }
        return reload(context.lead().code());
    }

    private LeadContext context(String code, String keycloakUserId) {
        ReadCrmPort.LeadSource lead = requireLead(code);
        CrmAccess.ManagedBranch managed = access.requireLeadManage(
                keycloakUserId,
                access.requireBranchById(lead.branchId()).code()
        );
        return new LeadContext(lead, managed);
    }

    private LeadDetail reload(String code) {
        return assembler.leads(List.of(requireLead(code))).getFirst();
    }

    private ReadCrmPort.LeadSource requireLead(String code) {
        return readPort.findLeadByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM lead not found: " + code));
    }

    private static DomainException concurrentlyModified(ReadCrmPort.LeadSource lead) {
        return DomainException.conflict(
                "CRM lead was concurrently modified or already processed: " + lead.code()
        );
    }

    private record LeadContext(
            ReadCrmPort.LeadSource lead,
            CrmAccess.ManagedBranch managed
    ) {
    }

    private record LeadAuditSnapshot(LeadStatus status, String convertedMemberCode) {
    }
}
