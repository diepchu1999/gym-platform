package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.SearchStockMovementsQuery;
import com.gym.inventory.application.view.StockMovementListItem;
import com.gym.shared.api.PageResponse;

@FunctionalInterface
public interface QueryStockMovementUseCase {
    PageResponse<StockMovementListItem> search(SearchStockMovementsQuery query);
}
