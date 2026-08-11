package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.command.CreateClassPassPurchaseCommand;
import com.gym.payment.application.port.in.CreateClassPassPurchaseUseCase;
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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Service
class ClassPassPurchaseCommandService implements CreateClassPassPurchaseUseCase {
    private static final String CLASS_PASS = "CLASS_PASS";
    private static final int MONEY_PRECISION = 14;
    private static final int MONEY_SCALE = 2;

    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final WriteCustomerOrderPort writeCustomerOrderPort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final PackagePlanDirectory packagePlanDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OrderDetailAssembler assembler;
    private final OrderCouponPricingService couponPricing;
    private final Clock clock;

    ClassPassPurchaseCommandService(
            ReadCustomerOrderPort readCustomerOrderPort,
            WriteCustomerOrderPort writeCustomerOrderPort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            PackagePlanDirectory packagePlanDirectory,
            BranchAuthorizationService authorizationService,
            OrderDetailAssembler assembler,
            OrderCouponPricingService couponPricing,
            Clock clock
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.writeCustomerOrderPort = writeCustomerOrderPort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.packagePlanDirectory = packagePlanDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.couponPricing = couponPricing;
        this.clock = clock;
    }

    @Override
    @Transactional
    public OrderDetail handle(CreateClassPassPurchaseCommand command) {
        BranchRef branch = branchDirectory.findRefByCode(command.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + command.branchCode()
                ));
        StaffPrincipalRef principal = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PACKAGE_SELL
        );

        Optional<CustomerOrder> existing = readCustomerOrderPort.findByIdempotencyKey(
                command.idempotencyKey()
        );
        if (existing.isPresent()) {
            return replay(existing.get(), command, branch);
        }
        if (!branch.active()) {
            throw DomainException.validation("Branch is inactive: " + branch.code());
        }

        MemberRef member = memberDirectory.findRefByCode(command.memberCode())
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + command.memberCode()
                ));
        PackagePlanRef packagePlan = packagePlanDirectory.findRefByCode(
                        command.packagePlanCode()
                )
                .orElseThrow(() -> DomainException.validation(
                        "packagePlanCode not found: " + command.packagePlanCode()
                ));
        validateClassPassPlan(packagePlan);

        BigDecimal unitPrice = requireMoney(packagePlan.price(), "packagePlan.price");
        Optional<WriteCustomerOrderPort.InsertedOrder> insertedOrder =
                writeCustomerOrderPort.insertDraft(new WriteCustomerOrderPort.NewOrder(
                        member.id(),
                        branch.id(),
                        OrderType.CLASS_PASS,
                        packagePlan.currency(),
                        command.idempotencyKey(),
                        command.requestFingerprint()
                ));
        if (insertedOrder.isEmpty()) {
            CustomerOrder concurrentWinner = readCustomerOrderPort.findByIdempotencyKey(
                            command.idempotencyKey()
                    )
                    .orElseThrow(() -> DomainException.conflict(
                            "Idempotent order creation is still in progress; please retry"
                    ));
            return replay(concurrentWinner, command, branch);
        }

        long orderId = insertedOrder.get().id();
        writeCustomerOrderPort.insertItems(orderId, List.of(
                new WriteCustomerOrderPort.NewOrderItem(
                        OrderItemType.SESSION,
                        packagePlan.id(),
                        packagePlan.name(),
                        command.quantity(),
                        unitPrice,
                        unitPrice
                )
        ));
        BigDecimal recalculatedTotal = writeCustomerOrderPort.recalculateDraftTotal(orderId)
                .orElseThrow(() -> DomainException.conflict(
                        "Order total could not be calculated from its items"
                ));
        if (recalculatedTotal.compareTo(unitPrice) != 0) {
            throw DomainException.conflict("Order total does not match its item total");
        }
        couponPricing.applyIfRequested(
                command.couponCode(), member.id(), orderId, insertedOrder.get().code(),
                branch.id(), OrderType.CLASS_PASS, recalculatedTotal,
                packagePlan.currency(), principal, OffsetDateTime.now(clock)
        );
        if (writeCustomerOrderPort.moveClassPassDraftToPendingPayment(
                insertedOrder.get().code()
        ) == 0) {
            throw DomainException.conflict(
                    "Class-pass order could not move from DRAFT to PENDING_PAYMENT"
            );
        }

        CustomerOrder created = readCustomerOrderPort.findById(orderId)
                .orElseThrow(() -> DomainException.notFound(
                        "Order could not be reloaded after creation: " + orderId
                ));
        return assembler.toDetail(
                created,
                readCustomerOrderPort.listItems(orderId),
                branch
        );
    }

    private OrderDetail replay(
            CustomerOrder existing,
            CreateClassPassPurchaseCommand command,
            BranchRef branch
    ) {
        if (!command.requestFingerprint().equals(existing.requestFingerprint())
                || existing.orderType() != OrderType.CLASS_PASS) {
            throw DomainException.conflict(
                    "Idempotency-Key has already been used for a different request"
            );
        }
        return assembler.toDetail(
                existing,
                readCustomerOrderPort.listItems(existing.id()),
                branch
        );
    }

    private static void validateClassPassPlan(PackagePlanRef packagePlan) {
        if (!packagePlan.active()) {
            throw DomainException.validation("Package plan is inactive: " + packagePlan.code());
        }
        if (!CLASS_PASS.equals(packagePlan.packageType())) {
            throw DomainException.validation(
                    "Class-pass purchase requires packageType=CLASS_PASS"
            );
        }
        if (packagePlan.totalSessions() == null || packagePlan.totalSessions() <= 0) {
            throw DomainException.validation("Class-pass totalSessions must be > 0");
        }
        ActivationPeriod.requirePositiveDuration(packagePlan.durationDays());
        requireCurrency(packagePlan.currency());
    }

    private static BigDecimal requireMoney(BigDecimal amount, String field) {
        if (amount == null || amount.signum() < 0) {
            throw DomainException.validation(field + " must be >= 0");
        }
        BigDecimal normalized;
        try {
            normalized = amount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation(field + " must have at most 2 decimal places");
        }
        if (normalized.precision() > MONEY_PRECISION) {
            throw DomainException.validation(field + " exceeds NUMERIC(14,2)");
        }
        return normalized;
    }

    private static void requireCurrency(String currency) {
        if (currency == null || !currency.matches("^[A-Z]{3}$")) {
            throw DomainException.validation("Package plan currency is invalid");
        }
    }
}
