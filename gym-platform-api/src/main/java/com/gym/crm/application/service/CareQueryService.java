package com.gym.crm.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.crm.application.port.in.QueryCareUseCase;
import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.application.query.GetCrmResourceQuery;
import com.gym.crm.application.query.SearchCareNotesQuery;
import com.gym.crm.application.query.SearchCareTasksQuery;
import com.gym.crm.application.view.CareNoteDetail;
import com.gym.crm.application.view.CareTaskDetail;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class CareQueryService implements QueryCareUseCase {
    private final ReadCrmPort readPort;
    private final CrmAccess access;
    private final CrmViewAssembler assembler;
    private final MemberDirectory memberDirectory;

    CareQueryService(
            ReadCrmPort readPort,
            CrmAccess access,
            CrmViewAssembler assembler,
            MemberDirectory memberDirectory
    ) {
        this.readPort = readPort;
        this.access = access;
        this.assembler = assembler;
        this.memberDirectory = memberDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public CareTaskDetail getTask(GetCrmResourceQuery query) {
        ReadCrmPort.CareTaskSource source = requireTask(query.code());
        access.requireView(
                query.keycloakUserId(),
                access.requireBranchById(source.branchId()).code()
        );
        return assembler.tasks(List.of(source)).getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CareTaskDetail> searchTasks(SearchCareTasksQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        MemberRef member = query.memberCode() == null ? null : requireMember(query.memberCode());
        ReadCrmPort.LeadSource lead = query.leadCode() == null
                ? null : requireLead(query.leadCode());
        if (lead != null && lead.branchId() != branch.id()) {
            throw DomainException.validation(
                    "Lead " + lead.code() + " does not belong to branch " + branch.code()
            );
        }
        StaffRef assignee = access.optionalAssignee(query.assignedEmployeeCode(), branch);
        PageResponse<ReadCrmPort.CareTaskSource> source = readPort.searchCareTasks(
                new ReadCrmPort.CareTaskSearchCriteria(
                        branch.id(), member == null ? null : member.id(),
                        lead == null ? null : lead.id(), query.taskType(), query.status(),
                        assignee == null ? null : assignee.id(), query.pageIndex(), query.size()
                )
        );
        return map(source, assembler.tasks(source.items()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CareNoteDetail> searchNotes(SearchCareNotesQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        MemberRef member = requireMember(query.memberCode());
        PageResponse<ReadCrmPort.CareNoteSource> source = readPort.searchCareNotes(
                new ReadCrmPort.CareNoteSearchCriteria(
                        branch.id(), member.id(), query.noteType(), query.pageIndex(), query.size()
                )
        );
        return map(source, assembler.notes(source.items()));
    }

    private ReadCrmPort.CareTaskSource requireTask(String code) {
        return readPort.findCareTaskByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM care task not found: " + code));
    }

    private ReadCrmPort.LeadSource requireLead(String code) {
        return readPort.findLeadByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM lead not found: " + code));
    }

    private MemberRef requireMember(String code) {
        return memberDirectory.findRefByCode(code)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + code));
    }

    private static <S, T> PageResponse<T> map(PageResponse<S> source, List<T> items) {
        return PageResponse.of(
                items, source.total(), source.page(), source.size(), source.totalPages(),
                source.hasNext(), source.hasPrevious()
        );
    }
}
