package com.gym.payment.application.port.in;

import com.gym.payment.application.query.SearchPaymentsQuery;
import com.gym.payment.application.view.PaymentListItem;
import com.gym.shared.api.PageResponse;

public interface SearchPaymentsUseCase {
    PageResponse<PaymentListItem> handle(SearchPaymentsQuery query);
}
