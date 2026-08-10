package com.gym.equipment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.equipment.application.port.in.QueryMaintenanceTicketUseCase;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.query.GetEquipmentResourceQuery;
import com.gym.equipment.application.query.SearchMaintenanceTicketsQuery;
import com.gym.equipment.application.view.MaintenanceTicketDetail;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class MaintenanceTicketQueryService implements QueryMaintenanceTicketUseCase {
    private final ReadEquipmentPort readPort;
    private final EquipmentAccess access;
    private final EquipmentViewAssembler assembler;

    MaintenanceTicketQueryService(
            ReadEquipmentPort readPort,
            EquipmentAccess access,
            EquipmentViewAssembler assembler
    ) {
        this.readPort = readPort;
        this.access = access;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public MaintenanceTicketDetail get(GetEquipmentResourceQuery query) {
        ReadEquipmentPort.MaintenanceTicketSource ticket = requireTicket(query.code());
        BranchRef branch = access.requireBranchById(ticket.branchId());
        access.requireView(query.keycloakUserId(), branch.code());
        return assembler.tickets(List.of(ticket)).getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MaintenanceTicketDetail> search(
            SearchMaintenanceTicketsQuery query
    ) {
        BranchRef branch = access.requireView(
                query.keycloakUserId(),
                query.branchCode()
        );
        PageResponse<ReadEquipmentPort.MaintenanceTicketSource> source =
                readPort.searchTickets(new ReadEquipmentPort.TicketSearchCriteria(
                        branch.id(),
                        query.keyword(),
                        query.assetCode(),
                        query.status(),
                        query.priority(),
                        query.pageIndex(),
                        query.size()
                ));
        return PageResponse.of(
                assembler.tickets(source.items()),
                source.total(),
                source.page(),
                source.size(),
                source.totalPages(),
                source.hasNext(),
                source.hasPrevious()
        );
    }

    private ReadEquipmentPort.MaintenanceTicketSource requireTicket(String ticketCode) {
        return readPort.findTicketByCode(ticketCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Maintenance ticket not found: " + ticketCode
                ));
    }
}
