package com.gym.payment.application.service;

import com.gym.inventory.api.InventorySaleDirectory;
import com.gym.inventory.api.InventorySaleProvisioning;
import com.gym.inventory.api.InventorySaleType;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
class InventorySalePaymentPreparationService {
    private final ReadCustomerOrderPort orders;
    private final InventorySaleDirectory inventorySales;

    InventorySalePaymentPreparationService(
            ReadCustomerOrderPort orders,
            InventorySaleDirectory inventorySales
    ) {
        this.orders = orders;
        this.inventorySales = inventorySales;
    }

    PreparedInventorySalePayment prepare(CustomerOrder order, long soldByStaffId) {
        InventorySaleType saleType = requireSaleOrder(order);
        List<CustomerOrderItem> items = orders.listItems(order.id());
        if (items.isEmpty()) {
            throw DomainException.validation("Inventory sale payment requires items");
        }
        OrderItemType requiredItemType = saleType == InventorySaleType.PANTRY
                ? OrderItemType.PANTRY
                : OrderItemType.PRODUCT;
        for (CustomerOrderItem item : items) {
            if (item.itemType() != requiredItemType
                    || item.referenceId() == null
                    || item.quantity() <= 0) {
                throw DomainException.validation(
                        "Inventory sale order contains an invalid item"
                );
            }
        }

        List<InventorySaleDirectory.SnapshotItem> snapshots = items.stream()
                .map(item -> new InventorySaleDirectory.SnapshotItem(
                        item.referenceId(),
                        item.quantity(),
                        item.unitPrice(),
                        item.lineAmount()
                ))
                .toList();
        inventorySales.validateSnapshot(
                order.branchId(), saleType, order.currency(), snapshots
        );
        BigDecimal itemTotal = items.stream()
                .map(CustomerOrderItem::lineAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        PaymentAmountPolicy.requireExactMatch(
                order.subtotalAmount(), order.currency(), itemTotal, order.currency()
        );

        return new PreparedInventorySalePayment(
                saleType,
                soldByStaffId,
                items.stream()
                        .map(item -> new InventorySaleProvisioning.Line(
                                item.id(), item.referenceId(), item.quantity()
                        ))
                        .toList()
        );
    }

    private static InventorySaleType requireSaleOrder(CustomerOrder order) {
        if ((order.orderType() != OrderType.POS_PRODUCT
                && order.orderType() != OrderType.PANTRY)
                || order.status() != OrderStatus.PENDING_PAYMENT
                || order.memberId() == null
                || order.contractId() != null) {
            throw DomainException.validation(
                    "Counter sale requires a contract-free POS_PRODUCT or PANTRY order "
                            + "in PENDING_PAYMENT"
            );
        }
        return InventorySaleType.valueOf(order.orderType().name());
    }
}
