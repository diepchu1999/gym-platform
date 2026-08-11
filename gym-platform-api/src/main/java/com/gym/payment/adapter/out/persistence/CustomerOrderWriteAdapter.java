package com.gym.payment.adapter.out.persistence;

import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.OrderType;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
class CustomerOrderWriteAdapter implements WriteCustomerOrderPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CustomerOrderWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<InsertedOrder> insertDraft(NewOrder order) {
        List<InsertedOrder> insertedOrders = jdbc.query(
                sql.load(CustomerOrderSqlPaths.INSERT_DRAFT),
                new MapSqlParameterSource()
                        .addValue("memberId", order.memberId())
                        .addValue("branchId", order.branchId())
                        .addValue("orderType", order.orderType().name())
                        .addValue("currency", order.currency())
                        .addValue("idempotencyKey", order.idempotencyKey())
                        .addValue("requestFingerprint", order.requestFingerprint()),
                (rs, rowNum) -> new InsertedOrder(
                        rs.getLong("id"),
                        rs.getString("order_code")
                )
        );
        return insertedOrders.stream().findFirst();
    }

    @Override
    public void insertItems(long orderId, List<NewOrderItem> items) {
        SqlParameterSource[] batches = items.stream()
                .map(item -> new MapSqlParameterSource()
                        .addValue("orderId", orderId)
                        .addValue("itemType", item.itemType().name())
                        .addValue("referenceId", item.referenceId())
                        .addValue("description", item.description())
                        .addValue("quantity", item.quantity())
                        .addValue("unitPrice", item.unitPrice())
                        .addValue("lineAmount", item.lineAmount()))
                .toArray(SqlParameterSource[]::new);
        int[] results = jdbc.batchUpdate(
                sql.load(CustomerOrderSqlPaths.INSERT_ITEM),
                batches
        );
        if (results.length != items.size()) {
            throw new IllegalStateException("Not all customer order items were inserted");
        }
    }

    @Override
    public Optional<BigDecimal> recalculateDraftTotal(long orderId) {
        List<BigDecimal> totals = jdbc.query(
                sql.load(CustomerOrderSqlPaths.RECALCULATE_TOTAL),
                new MapSqlParameterSource("orderId", orderId),
                (rs, rowNum) -> rs.getBigDecimal("total_amount")
        );
        return totals.stream().findFirst();
    }

    @Override
    public int applyCouponPrice(
            long orderId,
            long couponId,
            BigDecimal expectedSubtotal,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            String currency
    ) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.APPLY_COUPON_PRICE),
                new MapSqlParameterSource()
                        .addValue("orderId", orderId)
                        .addValue("couponId", couponId)
                        .addValue("expectedSubtotal", expectedSubtotal)
                        .addValue("discountAmount", discountAmount)
                        .addValue("totalAmount", totalAmount)
                        .addValue("currency", currency)
        );
    }

    @Override
    public int attachContract(long orderId, long contractId) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.ATTACH_CONTRACT),
                new MapSqlParameterSource()
                        .addValue("orderId", orderId)
                        .addValue("contractId", contractId)
        );
    }

    @Override
    public int moveDraftToPendingPayment(String orderCode) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.MOVE_DRAFT_TO_PENDING_PAYMENT),
                new MapSqlParameterSource("orderCode", orderCode)
        );
    }

    @Override
    public int moveClassPassDraftToPendingPayment(String orderCode) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.MOVE_CLASS_PASS_DRAFT_TO_PENDING_PAYMENT),
                new MapSqlParameterSource("orderCode", orderCode)
        );
    }

    @Override
    public int movePtSessionDraftToPendingPayment(String orderCode) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.MOVE_PT_SESSION_DRAFT_TO_PENDING_PAYMENT),
                new MapSqlParameterSource("orderCode", orderCode)
        );
    }

    @Override
    public int movePrivateRoomDraftToPendingPayment(String orderCode) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.MOVE_PRIVATE_ROOM_DRAFT_TO_PENDING_PAYMENT),
                new MapSqlParameterSource("orderCode", orderCode)
        );
    }

    @Override
    public int moveMassageDraftToPendingPayment(String orderCode) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.MOVE_MASSAGE_DRAFT_TO_PENDING_PAYMENT),
                new MapSqlParameterSource("orderCode", orderCode)
        );
    }

    @Override
    public int moveInventorySaleDraftToPendingPayment(
            String orderCode,
            OrderType orderType
    ) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.MOVE_INVENTORY_SALE_DRAFT_TO_PENDING_PAYMENT),
                new MapSqlParameterSource()
                        .addValue("orderCode", orderCode)
                        .addValue("orderType", orderType.name())
        );
    }

    @Override
    public int markPendingPaid(String orderCode, long paymentId) {
        return jdbc.update(
                sql.load(CustomerOrderSqlPaths.MARK_PENDING_PAID),
                new MapSqlParameterSource()
                        .addValue("orderCode", orderCode)
                        .addValue("paymentId", paymentId)
        );
    }
}
