package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchProductsQuery;
import com.gym.inventory.application.view.ProductDetail;
import com.gym.shared.api.PageResponse;

public interface QueryProductUseCase {
    ProductDetail get(GetInventoryResourceQuery query);

    PageResponse<ProductDetail> search(SearchProductsQuery query);
}
