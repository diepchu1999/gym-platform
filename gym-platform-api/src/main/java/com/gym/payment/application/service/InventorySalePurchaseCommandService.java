package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.api.InventorySaleDirectory;
import com.gym.inventory.api.InventorySaleQuote;
import com.gym.inventory.api.InventorySaleType;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.payment.application.command.CreateInventorySaleCommand;
import com.gym.payment.application.port.in.CreateInventorySaleUseCase;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderType;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.time.Clock;
import java.time.OffsetDateTime;

@Service
class InventorySalePurchaseCommandService implements CreateInventorySaleUseCase {
    private final ReadCustomerOrderPort readOrderPort;
    private final WriteCustomerOrderPort writeOrderPort;
    private final InventorySaleDirectory inventorySales;
    private final MemberDirectory members;
    private final BranchDirectory branches;
    private final BranchAuthorizationService authorizationService;
    private final OrderDetailAssembler assembler;
    private final OrderCouponPricingService couponPricing;
    private final Clock clock;

    InventorySalePurchaseCommandService(
            ReadCustomerOrderPort readOrderPort,
            WriteCustomerOrderPort writeOrderPort,
            InventorySaleDirectory inventorySales,
            MemberDirectory members,
            BranchDirectory branches,
            BranchAuthorizationService authorizationService,
            OrderDetailAssembler assembler,
            OrderCouponPricingService couponPricing,
            Clock clock
    ) {
        this.readOrderPort = readOrderPort;
        this.writeOrderPort = writeOrderPort;
        this.inventorySales = inventorySales;
        this.members = members;
        this.branches = branches;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.couponPricing = couponPricing;
        this.clock = clock;
    }

    @Override
    @Transactional
    public OrderDetail handle(CreateInventorySaleCommand command) {
        BranchRef branch = branches.findRefByCode(command.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + command.branchCode()
                ));
        StaffPrincipalRef principal = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                permission(command.saleType())
        );

        Optional<CustomerOrder> existing = readOrderPort.findByIdempotencyKey(
                command.idempotencyKey()
        );
        if (existing.isPresent()) {
            return replay(existing.get(), command, branch);
        }
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }
        MemberRef member = members.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + command.memberCode()
                ));
        InventorySaleQuote quote = inventorySales.quote(
                branch.id(),
                command.saleType(),
                command.items().stream()
                        .map(item -> new InventorySaleDirectory.RequestedItem(
                                item.productSku(), item.quantity()
                        ))
                        .toList()
        );

        Optional<WriteCustomerOrderPort.InsertedOrder> inserted =
                writeOrderPort.insertDraft(new WriteCustomerOrderPort.NewOrder(
                        member.id(),
                        branch.id(),
                        orderType(command.saleType()),
                        quote.currency(),
                        command.idempotencyKey(),
                        command.requestFingerprint()
                ));
        if (inserted.isEmpty()) {
            CustomerOrder concurrentWinner = readOrderPort.findByIdempotencyKey(
                            command.idempotencyKey()
                    )
                    .orElseThrow(() -> DomainException.conflict(
                            "Idempotent order creation is still in progress; please retry"
                    ));
            return replay(concurrentWinner, command, branch);
        }

        long orderId = inserted.get().id();
        writeOrderPort.insertItems(orderId, quote.items().stream()
                .map(item -> new WriteCustomerOrderPort.NewOrderItem(
                        itemType(command.saleType()),
                        item.productId(),
                        item.productName() + " (" + item.productSku() + ")",
                        item.quantity(),
                        item.unitPrice(),
                        item.lineAmount()
                ))
                .toList());
        java.math.BigDecimal total = writeOrderPort.recalculateDraftTotal(orderId)
                .orElseThrow(() -> DomainException.conflict(
                        "Sale order total could not be calculated from its items"
                ));
        if (total.compareTo(quote.totalAmount()) != 0) {
            throw DomainException.conflict("Sale order total does not match quoted items");
        }
        couponPricing.applyIfRequested(
                command.couponCode(), member.id(), orderId, inserted.get().code(),
                branch.id(), orderType(command.saleType()), total,
                quote.currency(), principal, OffsetDateTime.now(clock)
        );
        if (writeOrderPort.moveInventorySaleDraftToPendingPayment(
                inserted.get().code(), orderType(command.saleType())
        ) == 0) {
            throw DomainException.conflict(
                    "Sale order could not move from DRAFT to PENDING_PAYMENT"
            );
        }

        CustomerOrder created = readOrderPort.findById(orderId)
                .orElseThrow(() -> DomainException.notFound(
                        "Sale order could not be reloaded: " + inserted.get().code()
                ));
        return assembler.toDetail(created, readOrderPort.listItems(orderId), branch);
    }

    private OrderDetail replay(
            CustomerOrder order,
            CreateInventorySaleCommand command,
            BranchRef branch
    ) {
        if (!command.requestFingerprint().equals(order.requestFingerprint())
                || order.orderType() != orderType(command.saleType())) {
            throw DomainException.conflict(
                    "Idempotency-Key has already been used for a different request"
            );
        }
        return assembler.toDetail(order, readOrderPort.listItems(order.id()), branch);
    }

    private static SecurityPermission permission(InventorySaleType saleType) {
        return saleType == InventorySaleType.PANTRY
                ? SecurityPermission.PANTRY_SELL
                : SecurityPermission.POS_SELL;
    }

    private static OrderType orderType(InventorySaleType saleType) {
        return OrderType.valueOf(saleType.name());
    }

    private static OrderItemType itemType(InventorySaleType saleType) {
        return saleType == InventorySaleType.PANTRY
                ? OrderItemType.PANTRY
                : OrderItemType.PRODUCT;
    }
}
