package com.gym.payment.application.port.in;

import com.gym.payment.application.query.SearchOrdersQuery;
import com.gym.payment.application.view.OrderListItem;
import com.gym.shared.api.PageResponse;

@FunctionalInterface
public interface SearchOrdersUseCase {
    PageResponse<OrderListItem> handle(SearchOrdersQuery query);
}
