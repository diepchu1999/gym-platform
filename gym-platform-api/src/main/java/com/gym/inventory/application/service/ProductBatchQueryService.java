package com.gym.inventory.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.in.QueryProductBatchUseCase;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.query.SearchProductBatchesQuery;
import com.gym.inventory.application.view.ProductBatchListItem;
import com.gym.inventory.domain.InventoryBusinessTime;
import com.gym.shared.api.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
class ProductBatchQueryService implements QueryProductBatchUseCase {
    private final ReadProductBatchPort readPort;
    private final InventoryAccess access;
    private final Clock clock;

    ProductBatchQueryService(
            ReadProductBatchPort readPort,
            InventoryAccess access,
            Clock clock
    ) {
        this.readPort = readPort;
        this.access = access;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductBatchListItem> search(SearchProductBatchesQuery query) {
        BranchRef branch = access.requireView(
                query.keycloakUserId(), query.branchCode()
        );
        LocalDate today = LocalDate.now(clock.withZone(
                InventoryBusinessTime.BUSINESS_ZONE
        ));
        return readPort.search(new ReadProductBatchPort.SearchCriteria(
                branch.id(),
                query.productSku(),
                query.expired(),
                today,
                query.pageIndex(),
                query.size()
        )).map(source -> InventoryAssemblers.batch(source, branch, today));
    }
}
