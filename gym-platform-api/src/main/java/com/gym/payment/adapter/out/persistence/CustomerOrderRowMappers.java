package com.gym.payment.adapter.out.persistence;

import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class CustomerOrderRowMappers {
    static final RowMapper<CustomerOrder> CUSTOMER_ORDER = (rs, rowNum) -> CustomerOrder.of(
            Rows.longValue(rs, "id"),
            Rows.string(rs, "order_code"),
            Rows.longOrNull(rs, "member_id"),
            Rows.longValue(rs, "branch_id"),
            OrderType.valueOf(Rows.string(rs, "order_type")),
            Rows.longOrNull(rs, "contract_id"),
            Rows.longOrNull(rs, "coupon_id"),
            OrderStatus.valueOf(Rows.string(rs, "status")),
            Rows.bigDecimal(rs, "subtotal_amount"),
            Rows.bigDecimal(rs, "discount_amount"),
            Rows.bigDecimal(rs, "total_amount"),
            Rows.string(rs, "currency"),
            Rows.string(rs, "idempotency_key"),
            Rows.string(rs, "request_fingerprint"),
            Rows.dateTime(rs, "created_at"),
            Rows.dateTime(rs, "updated_at")
    );

    static final RowMapper<CustomerOrderItem> CUSTOMER_ORDER_ITEM =
            (rs, rowNum) -> new CustomerOrderItem(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "order_id"),
                    OrderItemType.valueOf(Rows.string(rs, "item_type")),
                    Rows.longOrNull(rs, "ref_id"),
                    Rows.string(rs, "description"),
                    Rows.intValue(rs, "quantity"),
                    Rows.bigDecimal(rs, "unit_price"),
                    Rows.bigDecimal(rs, "line_amount"),
                    Rows.dateTime(rs, "created_at")
            );

    static final RowMapper<ReadCustomerOrderPort.OrderListSource> ORDER_LIST_SOURCE =
            (rs, rowNum) -> new ReadCustomerOrderPort.OrderListSource(
                    Rows.string(rs, "order_code"),
                    OrderType.valueOf(Rows.string(rs, "order_type")),
                    Rows.longValue(rs, "member_id"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longValue(rs, "item_reference_id"),
                    Rows.longOrNull(rs, "contract_id"),
                    OrderStatus.valueOf(Rows.string(rs, "status")),
                    Rows.bigDecimal(rs, "total_amount"),
                    Rows.string(rs, "currency"),
                    Rows.dateTime(rs, "created_at")
            );

    private CustomerOrderRowMappers() {
    }
}
