package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchStockTransfersQuery;
import com.gym.inventory.application.view.StockTransferDetail;
import com.gym.inventory.application.view.StockTransferListItem;
import com.gym.shared.api.PageResponse;

public interface QueryStockTransferUseCase {
    StockTransferDetail get(GetInventoryResourceQuery query);

    PageResponse<StockTransferListItem> search(SearchStockTransfersQuery query);
}
