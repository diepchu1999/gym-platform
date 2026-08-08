package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.SearchInventoryStockQuery;
import com.gym.inventory.application.view.InventoryStockListItem;
import com.gym.shared.api.PageResponse;

@FunctionalInterface
public interface QueryInventoryStockUseCase {
    PageResponse<InventoryStockListItem> search(SearchInventoryStockQuery query);
}
