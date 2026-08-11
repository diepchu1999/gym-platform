package com.gym.crm.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.crm.application.command.AssignCrmTicketCommand;
import com.gym.crm.application.command.CreateCrmTicketCommand;
import com.gym.crm.application.command.CrmTicketActionCommand;
import com.gym.crm.application.command.ResolveCrmTicketCommand;
import com.gym.crm.application.port.in.ManageCrmTicketUseCase;
import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.application.port.out.WriteCrmPort;
import com.gym.crm.application.view.CrmTicketDetail;
import com.gym.crm.domain.CrmTicketStatus;
import com.gym.crm.domain.CrmTicketTransitionPolicy;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

@Service
class CrmTicketCommandService implements ManageCrmTicketUseCase {
    private final ReadCrmPort readPort;
    private final WriteCrmPort writePort;
    private final CrmAccess access;
    private final CrmViewAssembler assembler;
    private final MemberDirectory memberDirectory;
    private final AuditRecorder auditRecorder;

    CrmTicketCommandService(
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
    public CrmTicketDetail create(CreateCrmTicketCommand command) {
        CrmAccess.ManagedBranch managed = access.requireTicketCreate(
                command.keycloakUserId(), command.branchCode()
        );
        MemberRef member = command.memberCode() == null ? null : requireMember(command.memberCode());
        WriteCrmPort.InsertedResource inserted = writePort.createTicket(new WriteCrmPort.NewTicket(
                member == null ? null : member.id(), managed.branch().id(), command.category(),
                command.priority(), command.description()
        ));
        return reload(inserted.code());
    }

    @Override
    @Transactional
    public CrmTicketDetail assign(AssignCrmTicketCommand command) {
        TicketContext context = context(command.ticketCode(), command.keycloakUserId());
        CrmTicketTransitionPolicy.requireTransition(context.ticket().status(), CrmTicketStatus.ASSIGNED);
        StaffRef assignee = access.requireAssignee(
                command.assigneeEmployeeCode(), context.managed().branch()
        );
        if (writePort.assignTicket(context.ticket().ticketCode(), assignee.id()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        return reload(context.ticket().ticketCode());
    }

    @Override
    @Transactional
    public CrmTicketDetail start(CrmTicketActionCommand command) {
        return transition(command, CrmTicketStatus.IN_PROGRESS, writePort::startTicket);
    }

    @Override
    @Transactional
    public CrmTicketDetail waitForCustomer(CrmTicketActionCommand command) {
        return transition(
                command, CrmTicketStatus.WAITING_CUSTOMER, writePort::waitForCustomer
        );
    }

    @Override
    @Transactional
    public CrmTicketDetail resume(CrmTicketActionCommand command) {
        return transition(command, CrmTicketStatus.IN_PROGRESS, writePort::resumeTicket);
    }

    @Override
    @Transactional
    public CrmTicketDetail resolve(ResolveCrmTicketCommand command) {
        TicketContext context = context(command.ticketCode(), command.keycloakUserId());
        CrmTicketTransitionPolicy.requireTransition(context.ticket().status(), CrmTicketStatus.RESOLVED);
        if (writePort.resolveTicket(context.ticket().ticketCode(), command.resolution()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        return reload(context.ticket().ticketCode());
    }

    @Override
    @Transactional
    public CrmTicketDetail close(CrmTicketActionCommand command) {
        TicketContext context = context(command.ticketCode(), command.keycloakUserId());
        CrmTicketTransitionPolicy.requireTransition(context.ticket().status(), CrmTicketStatus.CLOSED);
        if (writePort.closeTicket(context.ticket().ticketCode()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        auditRecorder.record(AuditRecord.staffAction(
                context.managed().actor(),
                "CRM_TICKET_CLOSED",
                "CRM_TICKET",
                context.ticket().id(),
                context.ticket().ticketCode(),
                context.managed().branch().id(),
                new TicketAuditSnapshot(context.ticket().status()),
                new TicketAuditSnapshot(CrmTicketStatus.CLOSED)
        ));
        return reload(context.ticket().ticketCode());
    }

    private CrmTicketDetail transition(
            CrmTicketActionCommand command,
            CrmTicketStatus target,
            Function<String, Integer> update
    ) {
        TicketContext context = context(command.ticketCode(), command.keycloakUserId());
        CrmTicketTransitionPolicy.requireTransition(context.ticket().status(), target);
        if (update.apply(context.ticket().ticketCode()) == 0) {
            throw concurrentlyModified(context.ticket());
        }
        return reload(context.ticket().ticketCode());
    }

    private TicketContext context(String code, String keycloakUserId) {
        ReadCrmPort.TicketSource ticket = requireTicket(code);
        CrmAccess.ManagedBranch managed = access.requireTicketManage(
                keycloakUserId,
                access.requireBranchById(ticket.branchId()).code()
        );
        return new TicketContext(ticket, managed);
    }

    private CrmTicketDetail reload(String code) {
        return assembler.tickets(List.of(requireTicket(code))).getFirst();
    }

    private ReadCrmPort.TicketSource requireTicket(String code) {
        return readPort.findTicketByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM ticket not found: " + code));
    }

    private MemberRef requireMember(String code) {
        return memberDirectory.findRefByCode(code)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + code));
    }

    private static DomainException concurrentlyModified(ReadCrmPort.TicketSource ticket) {
        return DomainException.conflict(
                "CRM ticket was concurrently modified or already processed: " + ticket.ticketCode()
        );
    }

    private record TicketContext(
            ReadCrmPort.TicketSource ticket,
            CrmAccess.ManagedBranch managed
    ) {
    }

    private record TicketAuditSnapshot(CrmTicketStatus status) {
    }
}
