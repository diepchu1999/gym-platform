package com.gym.equipment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.equipment.application.port.in.QueryMaintenanceHistoryUseCase;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.query.SearchMaintenanceHistoryQuery;
import com.gym.equipment.application.view.MaintenanceHistoryListItem;
import com.gym.shared.api.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MaintenanceHistoryQueryService implements QueryMaintenanceHistoryUseCase {
    private final ReadEquipmentPort readPort;
    private final EquipmentAccess access;
    private final EquipmentViewAssembler assembler;

    MaintenanceHistoryQueryService(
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
    public PageResponse<MaintenanceHistoryListItem> search(
            SearchMaintenanceHistoryQuery query
    ) {
        BranchRef branch = access.requireView(
                query.keycloakUserId(),
                query.branchCode()
        );
        PageResponse<ReadEquipmentPort.MaintenanceHistorySource> source =
                readPort.searchHistory(new ReadEquipmentPort.HistorySearchCriteria(
                        branch.id(),
                        query.assetCode(),
                        query.ticketCode(),
                        query.pageIndex(),
                        query.size()
                ));
        return PageResponse.of(
                assembler.history(source.items()),
                source.total(),
                source.page(),
                source.size(),
                source.totalPages(),
                source.hasNext(),
                source.hasPrevious()
        );
    }
}
