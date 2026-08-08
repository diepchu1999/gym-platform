package com.gym.inventory.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.in.QueryStockMovementUseCase;
import com.gym.inventory.application.port.out.ReadInventoryStockPort;
import com.gym.inventory.application.query.SearchStockMovementsQuery;
import com.gym.inventory.application.view.StockMovementListItem;
import com.gym.shared.api.PageResponse;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class StockMovementQueryService implements QueryStockMovementUseCase {
    private final ReadInventoryStockPort readPort;
    private final StaffDirectory staffDirectory;
    private final InventoryAccess access;

    StockMovementQueryService(
            ReadInventoryStockPort readPort,
            StaffDirectory staffDirectory,
            InventoryAccess access
    ) {
        this.readPort = readPort;
        this.staffDirectory = staffDirectory;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockMovementListItem> search(SearchStockMovementsQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        PageResponse<ReadInventoryStockPort.StockMovementSource> page =
                readPort.searchMovements(new ReadInventoryStockPort.MovementSearchCriteria(
                        branch.id(),
                        query.productSku(),
                        query.movementType(),
                        query.pageIndex(),
                        query.size()
                ));
        Map<Long, StaffRef> staff = staffDirectory.findRefsByIds(
                        page.items().stream()
                                .map(ReadInventoryStockPort.StockMovementSource::createdBy)
                                .filter(Objects::nonNull)
                                .distinct()
                                .toList()
                ).stream()
                .collect(Collectors.toMap(StaffRef::id, Function.identity()));
        return page.map(source -> InventoryAssemblers.movement(
                source,
                branch,
                source.createdBy() == null ? null : staff.get(source.createdBy())
        ));
    }
}
