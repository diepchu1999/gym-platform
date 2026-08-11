package com.gym.payment.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractProvisioning;
import com.gym.contract.api.ContractRef;
import com.gym.kyc.api.KycDirectory;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.payment.application.command.CreatePackagePurchaseCommand;
import com.gym.payment.application.port.in.CreatePackagePurchaseUseCase;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.application.view.OrderDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderItemType;
import com.gym.payment.domain.OrderStatus;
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
import java.util.Set;

@Service
class PackagePurchaseCommandService implements CreatePackagePurchaseUseCase {
    private static final Set<String> SUPPORTED_PACKAGE_TYPES = Set.of(
            "MONTHLY",
            "QUARTERLY",
            "YEARLY",
            "VIP",
            "STUDENT"
    );
    private static final int MONEY_PRECISION = 14;
    private static final int MONEY_SCALE = 2;

    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final WriteCustomerOrderPort writeCustomerOrderPort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;
    private final PackagePlanDirectory packagePlanDirectory;
    private final KycDirectory kycDirectory;
    private final ContractProvisioning contractProvisioning;
    private final BranchAuthorizationService authorizationService;
    private final OrderDetailAssembler assembler;
    private final OrderCouponPricingService couponPricing;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    PackagePurchaseCommandService(
            ReadCustomerOrderPort readCustomerOrderPort,
            WriteCustomerOrderPort writeCustomerOrderPort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory,
            PackagePlanDirectory packagePlanDirectory,
            KycDirectory kycDirectory,
            ContractProvisioning contractProvisioning,
            BranchAuthorizationService authorizationService,
            OrderDetailAssembler assembler,
            OrderCouponPricingService couponPricing,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.writeCustomerOrderPort = writeCustomerOrderPort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
        this.packagePlanDirectory = packagePlanDirectory;
        this.kycDirectory = kycDirectory;
        this.contractProvisioning = contractProvisioning;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.couponPricing = couponPricing;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public OrderDetail handle(CreatePackagePurchaseCommand command) {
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
        validatePackagePlan(packagePlan, member.id());

        BigDecimal unitPrice = requireMoney(packagePlan.price(), "packagePlan.price");
        BigDecimal lineAmount = requireMoney(
                unitPrice.multiply(BigDecimal.valueOf(command.quantity())),
                "lineAmount"
        );
        Optional<WriteCustomerOrderPort.InsertedOrder> insertedOrder =
                writeCustomerOrderPort.insertDraft(
                new WriteCustomerOrderPort.NewOrder(
                        member.id(),
                        branch.id(),
                        OrderType.PACKAGE,
                        packagePlan.currency(),
                        command.idempotencyKey(),
                        command.requestFingerprint()
                )
        );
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
                        OrderItemType.PACKAGE,
                        packagePlan.id(),
                        packagePlan.name(),
                        command.quantity(),
                        unitPrice,
                        lineAmount
                )
        ));
        BigDecimal recalculatedTotal = writeCustomerOrderPort.recalculateDraftTotal(orderId)
                .orElseThrow(() -> DomainException.conflict(
                        "Order total could not be calculated from its items"
                ));
        if (recalculatedTotal.compareTo(lineAmount) != 0) {
            throw DomainException.conflict("Order total does not match its item total");
        }

        BigDecimal payableTotal = couponPricing.applyIfRequested(
                command.couponCode(),
                member.id(),
                orderId,
                insertedOrder.get().code(),
                branch.id(),
                OrderType.PACKAGE,
                recalculatedTotal,
                packagePlan.currency(),
                principal,
                OffsetDateTime.now(clock)
        );

        ContractRef contract = contractProvisioning.createPendingSignatureForPackagePurchase(
                member.id(),
                packagePlan.id(),
                branch.id(),
                payableTotal,
                packagePlan.currency()
        );
        if (!contract.currency().equals(packagePlan.currency())
                || contract.totalAmount().compareTo(payableTotal) != 0) {
            throw DomainException.conflict("Contract amount or currency does not match the order");
        }
        if (writeCustomerOrderPort.attachContract(orderId, contract.id()) == 0) {
            throw DomainException.conflict("Contract could not be attached to the DRAFT order");
        }
        if (writeCustomerOrderPort.moveDraftToPendingPayment(insertedOrder.get().code()) == 0) {
            throw DomainException.conflict(
                    "Order could not move from DRAFT to PENDING_PAYMENT"
            );
        }

        CustomerOrder created = readCustomerOrderPort.findById(orderId)
                .orElseThrow(() -> DomainException.notFound(
                        "Order could not be reloaded after creation: " + orderId
                ));
        auditRecorder.record(AuditRecord.staffAction(
                principal,
                "PACKAGE_SALE_CREATED",
                "CUSTOMER_ORDER",
                created.id(),
                created.code(),
                branch.id(),
                null,
                new PackageSaleSnapshot(
                        created.status(),
                        command.memberCode(),
                        command.packagePlanCode(),
                        command.quantity(),
                        created.totalAmount(),
                        created.currency(),
                        contract.code()
                )
        ));
        return assembler.toDetail(
                created,
                readCustomerOrderPort.listItems(orderId),
                branch
        );
    }

    private OrderDetail replay(
            CustomerOrder existing,
            CreatePackagePurchaseCommand command,
            BranchRef branch
    ) {
        if (!command.requestFingerprint().equals(existing.requestFingerprint())
                || existing.orderType() != OrderType.PACKAGE) {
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

    private void validatePackagePlan(PackagePlanRef packagePlan, long memberId) {
        if (!packagePlan.active()) {
            throw DomainException.validation("Package plan is inactive: " + packagePlan.code());
        }
        if (!SUPPORTED_PACKAGE_TYPES.contains(packagePlan.packageType())) {
            throw DomainException.validation(
                    "Package type is not supported by package-purchase: "
                            + packagePlan.packageType()
            );
        }
        boolean requiresStudentVerification = "STUDENT".equals(packagePlan.packageType())
                || packagePlan.studentOnly();
        if (requiresStudentVerification
                && !kycDirectory.isStudentVerificationApproved(
                        memberId,
                        OffsetDateTime.now(clock)
                )) {
            throw DomainException.validation(
                    "An approved, unexpired student verification is required"
            );
        }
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

    private record PackageSaleSnapshot(
            OrderStatus status,
            String memberCode,
            String packagePlanCode,
            int quantity,
            BigDecimal totalAmount,
            String currency,
            String contractCode
    ) {
    }
}
