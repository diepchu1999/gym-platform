package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchPurchaseOrdersQuery;
import com.gym.inventory.application.view.PurchaseOrderDetail;
import com.gym.inventory.application.view.PurchaseOrderListItem;
import com.gym.shared.api.PageResponse;

public interface QueryPurchaseOrderUseCase {
    PurchaseOrderDetail get(GetInventoryResourceQuery query);

    PageResponse<PurchaseOrderListItem> search(SearchPurchaseOrdersQuery query);
}
