package com.gym.payment.application.service;

import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.pt.api.PtPackagePlanTierDirectory;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
class PtSessionPaymentPreparationService {
    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final PackagePlanDirectory packagePlanDirectory;
    private final PtPackagePlanTierDirectory tierDirectory;

    PtSessionPaymentPreparationService(
            ReadCustomerOrderPort readCustomerOrderPort,
            PackagePlanDirectory packagePlanDirectory,
            PtPackagePlanTierDirectory tierDirectory
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.packagePlanDirectory = packagePlanDirectory;
        this.tierDirectory = tierDirectory;
    }

    PreparedPtSessionPayment prepare(CustomerOrder order) {
        if (order.orderType() != OrderType.PT_SESSION
                || order.status() != OrderStatus.PENDING_PAYMENT
                || order.memberId() == null
                || order.contractId() != null) {
            throw DomainException.validation(
                    "Payment requires a contract-free PT_SESSION order in PENDING_PAYMENT"
            );
        }
        List<CustomerOrderItem> items = readCustomerOrderPort.listItems(order.id());
        if (items.size() != 1
                || items.getFirst().itemType() != OrderItemType.SESSION
                || items.getFirst().referenceId() == null
                || items.getFirst().quantity() != 1) {
            throw DomainException.validation(
                    "PT-session payment requires exactly one SESSION order item with quantity=1"
            );
        }

        CustomerOrderItem item = items.getFirst();
        BigDecimal lineAmount = item.unitPrice().multiply(BigDecimal.valueOf(item.quantity()));
        PaymentAmountPolicy.requireExactMatch(
                order.subtotalAmount(),
                order.currency(),
                lineAmount,
                order.currency()
        );
        PackagePlanRef packagePlan = packagePlanDirectory.findRefById(item.referenceId())
                .orElseThrow(() -> DomainException.notFound(
                        "Package plan not found for PT-session order: " + order.code()
                ));
        if (!"PT_SESSION".equals(packagePlan.packageType())) {
            throw DomainException.validation(
                    "PT-session order item must reference packageType=PT_SESSION"
            );
        }
        if (packagePlan.totalSessions() == null || packagePlan.totalSessions() <= 0) {
            throw DomainException.validation("PT-session totalSessions must be > 0");
        }
        ActivationPeriod.requirePositiveDuration(packagePlan.durationDays());
        if (tierDirectory.findByPackagePlanId(packagePlan.id()).isEmpty()) {
            throw DomainException.conflict(
                    "PT package plan tier mapping is missing during payment activation"
            );
        }
        return new PreparedPtSessionPayment(packagePlan);
    }
}
