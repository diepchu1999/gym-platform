package com.gym.inventory.application.port.in;

import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchProductPartnersQuery;
import com.gym.inventory.application.view.ProductPartnerDetail;
import com.gym.shared.api.PageResponse;

public interface QueryProductPartnerUseCase {
    ProductPartnerDetail get(GetInventoryResourceQuery query);

    PageResponse<ProductPartnerDetail> search(SearchProductPartnersQuery query);
}
