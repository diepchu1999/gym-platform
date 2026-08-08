package com.gym.inventory.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.in.QueryInventoryStockUseCase;
import com.gym.inventory.application.port.out.ReadInventoryStockPort;
import com.gym.inventory.application.query.SearchInventoryStockQuery;
import com.gym.inventory.application.view.InventoryStockListItem;
import com.gym.shared.api.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class InventoryStockQueryService implements QueryInventoryStockUseCase {
    private final ReadInventoryStockPort readPort;
    private final InventoryAccess access;

    InventoryStockQueryService(ReadInventoryStockPort readPort, InventoryAccess access) {
        this.readPort = readPort;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryStockListItem> search(SearchInventoryStockQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        return readPort.searchStock(new ReadInventoryStockPort.StockSearchCriteria(
                branch.id(),
                query.keyword(),
                query.productType(),
                query.lowStock(),
                query.pageIndex(),
                query.size()
        )).map(source -> InventoryAssemblers.stock(source, branch));
    }
}
