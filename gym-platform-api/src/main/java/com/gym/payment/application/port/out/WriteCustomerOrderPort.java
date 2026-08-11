package com.gym.payment.application.port.out;

import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderType;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface WriteCustomerOrderPort {
    Optional<InsertedOrder> insertDraft(NewOrder order);

    void insertItems(long orderId, List<NewOrderItem> items);

    Optional<BigDecimal> recalculateDraftTotal(long orderId);

    int applyCouponPrice(
            long orderId,
            long couponId,
            BigDecimal expectedSubtotal,
            BigDecimal discountAmount,
            BigDecimal totalAmount,
            String currency
    );

    int attachContract(long orderId, long contractId);

    int moveDraftToPendingPayment(String orderCode);

    int moveClassPassDraftToPendingPayment(String orderCode);

    int movePtSessionDraftToPendingPayment(String orderCode);

    int movePrivateRoomDraftToPendingPayment(String orderCode);

    int moveMassageDraftToPendingPayment(String orderCode);

    int moveInventorySaleDraftToPendingPayment(String orderCode, OrderType orderType);

    int markPendingPaid(String orderCode, long paymentId);

    record NewOrder(
            long memberId,
            long branchId,
            OrderType orderType,
            String currency,
            String idempotencyKey,
            String requestFingerprint
    ) {
    }

    record NewOrderItem(
            OrderItemType itemType,
            long referenceId,
            String description,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineAmount
    ) {
    }

    record InsertedOrder(long id, String code) {
    }
}
