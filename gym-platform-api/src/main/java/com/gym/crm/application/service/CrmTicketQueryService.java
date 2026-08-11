package com.gym.crm.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.crm.application.port.in.QueryCrmTicketUseCase;
import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.application.query.GetCrmResourceQuery;
import com.gym.crm.application.query.SearchCrmTicketsQuery;
import com.gym.crm.application.view.CrmTicketDetail;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class CrmTicketQueryService implements QueryCrmTicketUseCase {
    private final ReadCrmPort readPort;
    private final CrmAccess access;
    private final CrmViewAssembler assembler;

    CrmTicketQueryService(ReadCrmPort readPort, CrmAccess access, CrmViewAssembler assembler) {
        this.readPort = readPort;
        this.access = access;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public CrmTicketDetail get(GetCrmResourceQuery query) {
        ReadCrmPort.TicketSource source = requireTicket(query.code());
        access.requireView(
                query.keycloakUserId(),
                access.requireBranchById(source.branchId()).code()
        );
        return assembler.tickets(List.of(source)).getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CrmTicketDetail> search(SearchCrmTicketsQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        StaffRef assignee = access.optionalAssignee(query.assignedEmployeeCode(), branch);
        PageResponse<ReadCrmPort.TicketSource> source = readPort.searchTickets(
                new ReadCrmPort.TicketSearchCriteria(
                        branch.id(), query.keyword(), query.status(), query.priority(),
                        assignee == null ? null : assignee.id(), query.pageIndex(), query.size()
                )
        );
        return PageResponse.of(
                assembler.tickets(source.items()), source.total(), source.page(), source.size(),
                source.totalPages(), source.hasNext(), source.hasPrevious()
        );
    }

    private ReadCrmPort.TicketSource requireTicket(String code) {
        return readPort.findTicketByCode(code)
                .orElseThrow(() -> DomainException.notFound("CRM ticket not found: " + code));
    }
}
