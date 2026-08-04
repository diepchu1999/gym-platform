package com.gym.payment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.application.view.OrderItemDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
import com.gym.payment.domain.OrderItemType;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class OrderDetailAssembler {
    private final MemberDirectory memberDirectory;
    private final ContractDirectory contractDirectory;
    private final PackagePlanDirectory packagePlanDirectory;

    OrderDetailAssembler(
            MemberDirectory memberDirectory,
            ContractDirectory contractDirectory,
            PackagePlanDirectory packagePlanDirectory
    ) {
        this.memberDirectory = memberDirectory;
        this.contractDirectory = contractDirectory;
        this.packagePlanDirectory = packagePlanDirectory;
    }

    OrderDetail toDetail(
            CustomerOrder order,
            List<CustomerOrderItem> items,
            BranchRef branch
    ) {
        if (order.memberId() == null) {
            throw DomainException.notFound("Member reference is missing for order: " + order.code());
        }
        if (order.contractId() == null) {
            throw DomainException.notFound("Contract reference is missing for order: " + order.code());
        }
        MemberRef member = memberDirectory.findRefById(order.memberId())
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found for order: " + order.code()
                ));
        ContractRef contract = contractDirectory.findRefById(order.contractId())
                .orElseThrow(() -> DomainException.notFound(
                        "Contract not found for order: " + order.code()
                ));
        List<OrderItemDetail> itemDetails = items.stream().map(this::toItemDetail).toList();
        return new OrderDetail(
                order.code(),
                member.code(),
                member.fullName(),
                branch.code(),
                branch.name(),
                order.orderType().name(),
                contract.code(),
                order.status().name(),
                order.totalAmount(),
                order.currency(),
                itemDetails,
                order.createdAt(),
                order.updatedAt()
        );
    }

    private OrderItemDetail toItemDetail(CustomerOrderItem item) {
        String referenceCode = null;
        if (item.itemType() == OrderItemType.PACKAGE) {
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
}
