package com.gym.payment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.inventory.api.InventoryProductDirectory;
import com.gym.inventory.api.InventoryProductRef;
import com.gym.massage.api.MassagePaymentDirectory;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.application.view.OrderItemDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderType;
import com.gym.privateroom.api.PrivateRoomPaymentDirectory;
import com.gym.promotion.api.CouponDirectory;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class OrderDetailAssembler {
    private final MemberDirectory memberDirectory;
    private final ContractDirectory contractDirectory;
    private final PackagePlanDirectory packagePlanDirectory;
    private final PrivateRoomPaymentDirectory privateRoomDirectory;
    private final MassagePaymentDirectory massageDirectory;
    private final InventoryProductDirectory inventoryProducts;
    private final CouponDirectory couponDirectory;

    OrderDetailAssembler(
            MemberDirectory memberDirectory,
            ContractDirectory contractDirectory,
            PackagePlanDirectory packagePlanDirectory,
            PrivateRoomPaymentDirectory privateRoomDirectory,
            MassagePaymentDirectory massageDirectory,
            InventoryProductDirectory inventoryProducts,
            CouponDirectory couponDirectory
    ) {
        this.memberDirectory = memberDirectory;
        this.contractDirectory = contractDirectory;
        this.packagePlanDirectory = packagePlanDirectory;
        this.privateRoomDirectory = privateRoomDirectory;
        this.massageDirectory = massageDirectory;
        this.inventoryProducts = inventoryProducts;
        this.couponDirectory = couponDirectory;
    }

    OrderDetail toDetail(
            CustomerOrder order,
            List<CustomerOrderItem> items,
            BranchRef branch
    ) {
        if (order.memberId() == null) {
            throw DomainException.notFound("Member reference is missing for order: " + order.code());
        }
        MemberRef member = memberDirectory.findRefById(order.memberId())
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found for order: " + order.code()
                ));
        String contractCode = contractCode(order);
        Map<Long, InventoryProductRef> saleProducts = saleProducts(order, items);
        List<OrderItemDetail> itemDetails = items.stream()
                .map(item -> toItemDetail(order.orderType(), item, saleProducts))
                .toList();
        return new OrderDetail(
                order.code(),
                member.code(),
                member.fullName(),
                branch.code(),
                branch.name(),
                order.orderType().name(),
                contractCode,
                couponCode(order),
                order.status().name(),
                order.subtotalAmount(),
                order.discountAmount(),
                order.totalAmount(),
                order.currency(),
                itemDetails,
                order.createdAt(),
                order.updatedAt()
        );
    }

    private OrderItemDetail toItemDetail(
            OrderType orderType,
            CustomerOrderItem item,
            Map<Long, InventoryProductRef> saleProducts
    ) {
        String referenceCode = null;
        boolean packagePlanItem = item.itemType() == OrderItemType.PACKAGE
                || ((orderType == OrderType.CLASS_PASS
                    || orderType == OrderType.PT_SESSION)
                    && item.itemType() == OrderItemType.SESSION);
        if (packagePlanItem) {
            if (item.referenceId() == null) {
                throw DomainException.notFound(
                        "Package plan reference is missing for order item: " + item.id()
                );
            }
            PackagePlanRef packagePlan = packagePlanDirectory.findRefById(item.referenceId())
                    .orElseThrow(() -> DomainException.notFound(
                            "Package plan not found for order item: " + item.id()
                    ));
            referenceCode = packagePlan.code();
        } else if (orderType == OrderType.PRIVATE_ROOM
                && item.itemType() == OrderItemType.SESSION) {
            if (item.referenceId() == null) {
                throw DomainException.notFound(
                        "Private-room booking reference is missing for order item: "
                                + item.id()
                );
            }
            referenceCode = privateRoomDirectory.findPayableByBookingId(item.referenceId())
                    .orElseThrow(() -> DomainException.notFound(
                            "Private-room booking not found for order item: " + item.id()
                    ))
                    .bookingCode();
        } else if (orderType == OrderType.MASSAGE
                && item.itemType() == OrderItemType.SESSION) {
            if (item.referenceId() == null) {
                throw DomainException.notFound(
                        "Massage booking reference is missing for order item: "
                                + item.id()
                );
            }
            referenceCode = massageDirectory.findPayableByBookingId(item.referenceId())
                    .orElseThrow(() -> DomainException.notFound(
                            "Massage booking not found for order item: " + item.id()
                    ))
                    .bookingCode();
        } else if ((orderType == OrderType.POS_PRODUCT || orderType == OrderType.PANTRY)
                && (item.itemType() == OrderItemType.PRODUCT
                    || item.itemType() == OrderItemType.PANTRY)) {
            if (item.referenceId() == null) {
                throw DomainException.notFound(
                        "Product reference is missing for sale order item: " + item.id()
                );
            }
            InventoryProductRef product = saleProducts.get(item.referenceId());
            if (product == null) {
                throw DomainException.notFound(
                        "Product not found for sale order item: " + item.id()
                );
            }
            referenceCode = product.sku();
        }
        return new OrderItemDetail(
                item.itemType().name(),
                referenceCode,
                item.description(),
                item.quantity(),
                item.unitPrice(),
                item.lineAmount()
        );
    }

    private Map<Long, InventoryProductRef> saleProducts(
            CustomerOrder order,
            List<CustomerOrderItem> items
    ) {
        if (order.orderType() != OrderType.POS_PRODUCT
                && order.orderType() != OrderType.PANTRY) {
            return Map.of();
        }
        List<Long> productIds = items.stream()
                .map(CustomerOrderItem::referenceId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        return inventoryProducts.findRefsByIds(productIds).stream()
                .collect(Collectors.toMap(InventoryProductRef::id, Function.identity()));
    }

    private String contractCode(CustomerOrder order) {
        if (order.contractId() == null) {
            if (order.orderType() == OrderType.PACKAGE) {
                throw DomainException.notFound(
                        "Contract reference is missing for order: " + order.code()
                );
            }
            return null;
        }
        return contractDirectory.findRefById(order.contractId())
                .map(ContractRef::code)
                .orElseThrow(() -> DomainException.notFound(
                        "Contract not found for order: " + order.code()
                ));
    }

    private String couponCode(CustomerOrder order) {
        if (order.couponId() == null) {
            return null;
        }
        return couponDirectory.findById(order.couponId())
                .orElseThrow(() -> DomainException.notFound(
                        "Coupon not found for order: " + order.code()
                ))
                .code();
    }
}
