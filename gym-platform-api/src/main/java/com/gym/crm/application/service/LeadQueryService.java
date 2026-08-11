package com.gym.crm.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.crm.application.port.in.QueryLeadUseCase;
import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.application.query.GetCrmResourceQuery;
import com.gym.crm.application.query.SearchLeadsQuery;
import com.gym.crm.application.view.LeadDetail;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class LeadQueryService implements QueryLeadUseCase {
    private final ReadCrmPort readPort;
    private final CrmAccess access;
    private final CrmViewAssembler assembler;

    LeadQueryService(ReadCrmPort readPort, CrmAccess access, CrmViewAssembler assembler) {
        this.readPort = readPort;
        this.access = access;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public LeadDetail get(GetCrmResourceQuery query) {
        ReadCrmPort.LeadSource source = requireLead(query.code());
        access.requireView(
                query.keycloakUserId(),
                access.requireBranchById(source.branchId()).code()
        );
        return assembler.leads(List.of(source)).getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LeadDetail> search(SearchLeadsQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        StaffRef assignee = access.optionalAssignee(query.assignedEmployeeCode(), branch);
        PageResponse<ReadCrmPort.LeadSource> source = readPort.searchLeads(
                new ReadCrmPort.LeadSearchCriteria(
                        branch.id(), query.keyword(), query.status(),
                        assignee == null ? null : assignee.id(), query.pageIndex(), query.size()
                )
        );
        return map(source, assembler.leads(source.items()));
    }

    private ReadCrmPort.LeadSource requireLead(String code) {
        return readPort.findLeadByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM lead not found: " + code));
    }

    private static <S, T> PageResponse<T> map(PageResponse<S> source, List<T> items) {
        return PageResponse.of(
                items, source.total(), source.page(), source.size(), source.totalPages(),
                source.hasNext(), source.hasPrevious()
        );
    }
}
