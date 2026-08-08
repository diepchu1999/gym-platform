package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchStockAdjustmentsQuery;
import com.gym.inventory.application.view.StockAdjustmentDetail;
import com.gym.shared.api.PageResponse;

public interface QueryStockAdjustmentUseCase {
    StockAdjustmentDetail get(GetInventoryResourceQuery query);

    PageResponse<StockAdjustmentDetail> search(SearchStockAdjustmentsQuery query);
}
