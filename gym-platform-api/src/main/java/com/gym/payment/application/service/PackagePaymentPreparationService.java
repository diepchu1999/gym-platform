package com.gym.payment.application.service;

import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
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
class PackagePaymentPreparationService {
    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final PackagePlanDirectory packagePlanDirectory;
    private final ContractDirectory contractDirectory;

    PackagePaymentPreparationService(
            ReadCustomerOrderPort readCustomerOrderPort,
            PackagePlanDirectory packagePlanDirectory,
            ContractDirectory contractDirectory
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.packagePlanDirectory = packagePlanDirectory;
        this.contractDirectory = contractDirectory;
    }

    PreparedPackagePayment prepare(CustomerOrder order) {
        if (order.orderType() != OrderType.PACKAGE
                || order.status() != OrderStatus.PENDING_PAYMENT
                || order.memberId() == null
                || order.contractId() == null) {
            throw DomainException.validation(
                    "Payment requires a complete PACKAGE order in PENDING_PAYMENT"
            );
        }
        List<CustomerOrderItem> items = readCustomerOrderPort.listItems(order.id());
        if (items.size() != 1
                || items.getFirst().itemType() != OrderItemType.PACKAGE
                || items.getFirst().referenceId() == null
                || items.getFirst().quantity() != 1) {
            throw DomainException.validation(
                    "Package payment requires exactly one PACKAGE order item with quantity=1"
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
                        "Package plan not found for order: " + order.code()
                ));
        ActivationPeriod.requirePositiveDuration(packagePlan.durationDays());

        ContractRef contract = contractDirectory.findRefById(order.contractId())
                .orElseThrow(() -> DomainException.notFound(
                        "Contract not found for order: " + order.code()
                ));
        boolean matching = contract.memberId() == order.memberId()
                && contract.packagePlanId() == packagePlan.id()
                && contract.saleBranchId() == order.branchId();
        if (!matching) {
            throw DomainException.conflict("Order and contract business references do not match");
        }
        PaymentActivationPolicy.requireSignedPendingContract(contract);
        PaymentAmountPolicy.requireExactMatch(
                order.totalAmount(),
                order.currency(),
                contract.totalAmount(),
                contract.currency()
        );
        return new PreparedPackagePayment(packagePlan, contract);
    }
}
