package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.SearchProductBatchesQuery;
import com.gym.inventory.application.view.ProductBatchListItem;
import com.gym.shared.api.PageResponse;

public interface QueryProductBatchUseCase {
    PageResponse<ProductBatchListItem> search(SearchProductBatchesQuery query);
}
