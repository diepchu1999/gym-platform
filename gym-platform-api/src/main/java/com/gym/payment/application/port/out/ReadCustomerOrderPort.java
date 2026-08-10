package com.gym.payment.application.port.out;

import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.shared.api.PageResponse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface ReadCustomerOrderPort {
    Optional<CustomerOrder> findByCode(String code);

    Optional<CustomerOrder> findById(long id);

    Optional<CustomerOrder> findByIdempotencyKey(String idempotencyKey);

    List<CustomerOrderItem> listItems(long orderId);

    PageResponse<OrderListSource> search(SearchCriteria criteria);

    record SearchCriteria(
            long branchId,
            Long memberId,
            OrderStatus status,
            int pageIndex,
            int size
    ) {
    }

    record OrderListSource(
            String orderCode,
            OrderType orderType,
            long memberId,
            long branchId,
            long itemReferenceId,
            Long contractId,
            OrderStatus status,
            BigDecimal totalAmount,
            String currency,
            OffsetDateTime createdAt
    ) {
    }
}
