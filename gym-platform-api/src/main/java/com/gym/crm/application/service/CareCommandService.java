package com.gym.crm.application.service;

import com.gym.crm.application.command.CareTaskActionCommand;
import com.gym.crm.application.command.CompleteCareTaskCommand;
import com.gym.crm.application.command.CreateCareNoteCommand;
import com.gym.crm.application.command.CreateCareTaskCommand;
import com.gym.crm.application.port.in.ManageCareUseCase;
import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.application.port.out.WriteCrmPort;
import com.gym.crm.application.view.CareNoteDetail;
import com.gym.crm.application.view.CareTaskDetail;
import com.gym.crm.domain.CareTaskStatus;
import com.gym.crm.domain.CareTaskTransitionPolicy;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.function.Function;

@Service
class CareCommandService implements ManageCareUseCase {
    private final ReadCrmPort readPort;
    private final WriteCrmPort writePort;
    private final CrmAccess access;
    private final CrmViewAssembler assembler;
    private final MemberDirectory memberDirectory;

    CareCommandService(
            ReadCrmPort readPort,
            WriteCrmPort writePort,
            CrmAccess access,
            CrmViewAssembler assembler,
            MemberDirectory memberDirectory
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.access = access;
        this.assembler = assembler;
        this.memberDirectory = memberDirectory;
    }

    @Override
    @Transactional
    public CareTaskDetail createTask(CreateCareTaskCommand command) {
        CrmAccess.ManagedBranch managed = access.requireCareManage(
                command.keycloakUserId(), command.branchCode()
        );
        StaffRef assignee = access.requireAssignee(
                command.assigneeEmployeeCode(), managed.branch()
        );
        MemberRef member = command.memberCode() == null ? null : requireMember(command.memberCode());
        ReadCrmPort.LeadSource lead = command.leadCode() == null
                ? null : requireLead(command.leadCode());
        if (lead != null && lead.branchId() != managed.branch().id()) {
            throw DomainException.validation(
                    "Lead " + lead.code() + " does not belong to branch " + managed.branch().code()
            );
        }
        WriteCrmPort.InsertedResource inserted = writePort.createCareTask(
                new WriteCrmPort.NewCareTask(
                        managed.branch().id(), member == null ? null : member.id(),
                        lead == null ? null : lead.id(), command.taskType(), assignee.id(),
                        command.dueAt(), command.note()
                )
        );
        return reloadTask(inserted.code());
    }

    @Override
    @Transactional
    public CareTaskDetail startTask(CareTaskActionCommand command) {
        return transition(command, CareTaskStatus.IN_PROGRESS, writePort::startCareTask);
    }

    @Override
    @Transactional
    public CareTaskDetail completeTask(CompleteCareTaskCommand command) {
        TaskContext context = context(command.taskCode(), command.keycloakUserId());
        CareTaskTransitionPolicy.requireTransition(context.task().status(), CareTaskStatus.DONE);
        if (writePort.completeCareTask(context.task().taskCode(), command.result()) == 0) {
            throw concurrentlyModified(context.task());
        }
        return reloadTask(context.task().taskCode());
    }

    @Override
    @Transactional
    public CareTaskDetail cancelTask(CareTaskActionCommand command) {
        return transition(command, CareTaskStatus.CANCELLED, writePort::cancelCareTask);
    }

    @Override
    @Transactional
    public CareNoteDetail addNote(CreateCareNoteCommand command) {
        CrmAccess.ManagedBranch managed = access.requireCareManage(
                command.keycloakUserId(), command.branchCode()
        );
        MemberRef member = requireMember(command.memberCode());
        WriteCrmPort.InsertedResource inserted = writePort.addCareNote(
                new WriteCrmPort.NewCareNote(
                        managed.branch().id(), member.id(), managed.actor().id(),
                        command.noteType(), command.note()
                )
        );
        return assembler.notes(List.of(requireNote(inserted.code()))).getFirst();
    }

    private CareTaskDetail transition(
            CareTaskActionCommand command,
            CareTaskStatus target,
            Function<String, Integer> update
    ) {
        TaskContext context = context(command.taskCode(), command.keycloakUserId());
        CareTaskTransitionPolicy.requireTransition(context.task().status(), target);
        if (update.apply(context.task().taskCode()) == 0) {
            throw concurrentlyModified(context.task());
        }
        return reloadTask(context.task().taskCode());
    }

    private TaskContext context(String code, String keycloakUserId) {
        ReadCrmPort.CareTaskSource task = requireTask(code);
        CrmAccess.ManagedBranch managed = access.requireCareManage(
                keycloakUserId,
                access.requireBranchById(task.branchId()).code()
        );
        return new TaskContext(task, managed);
    }

    private CareTaskDetail reloadTask(String code) {
        return assembler.tasks(List.of(requireTask(code))).getFirst();
    }

    private ReadCrmPort.CareTaskSource requireTask(String code) {
        return readPort.findCareTaskByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM care task not found: " + code));
    }

    private ReadCrmPort.CareNoteSource requireNote(String code) {
        return readPort.findCareNoteByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM care note not found: " + code));
    }

    private ReadCrmPort.LeadSource requireLead(String code) {
        return readPort.findLeadByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM lead not found: " + code));
    }

    private MemberRef requireMember(String code) {
        return memberDirectory.findRefByCode(code)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + code));
    }

    private static DomainException concurrentlyModified(ReadCrmPort.CareTaskSource task) {
        return DomainException.conflict(
                "CRM care task was concurrently modified or already processed: " + task.taskCode()
        );
    }

    private record TaskContext(
            ReadCrmPort.CareTaskSource task,
            CrmAccess.ManagedBranch managed
    ) {
    }
}
