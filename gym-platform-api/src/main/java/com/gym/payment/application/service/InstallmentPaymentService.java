package com.gym.payment.application.service;

import com.gym.payment.api.InstallmentActivationRef;
import com.gym.payment.api.InstallmentCandidateRef;
import com.gym.payment.api.InstallmentPaymentProvisioning;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WritePaymentPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
class InstallmentPaymentService implements InstallmentPaymentProvisioning {
    private static final Set<String> INSTALLMENT_PACKAGE_TYPES = Set.of("QUARTERLY", "YEARLY");
    private static final String IDEMPOTENCY_PREFIX = "installment:";

    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final ReadPaymentPort readPaymentPort;
    private final WritePaymentPort writePaymentPort;
    private final PackagePaymentPreparationService paymentPreparation;
    private final PaidPackageActivationService paidPackageActivation;
    private final OrderCouponSettlementService couponSettlement;

    InstallmentPaymentService(
            ReadCustomerOrderPort readCustomerOrderPort,
            ReadPaymentPort readPaymentPort,
            WritePaymentPort writePaymentPort,
            PackagePaymentPreparationService paymentPreparation,
            PaidPackageActivationService paidPackageActivation,
            OrderCouponSettlementService couponSettlement
    ) {
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.readPaymentPort = readPaymentPort;
        this.writePaymentPort = writePaymentPort;
        this.paymentPreparation = paymentPreparation;
        this.paidPackageActivation = paidPackageActivation;
        this.couponSettlement = couponSettlement;
    }

    @Override
    @Transactional(readOnly = true)
    public InstallmentCandidateRef requireEligibleCandidate(long orderId) {
        CustomerOrder order = requireOrder(orderId);
        PreparedPackagePayment prepared = requireInstallmentEligibility(order);
        return new InstallmentCandidateRef(
                order.id(),
                order.code(),
                prepared.packagePlan().code(),
                prepared.packagePlan().packageType()
        );
    }

    @Override
    @Transactional
    public InstallmentActivationRef activateDisbursed(
            long orderId,
            String applicationCode,
            String provider,
            OffsetDateTime disbursedAt
    ) {
        String normalizedApplicationCode = Validations.requireText(
                applicationCode,
                "applicationCode"
        );
        String normalizedProvider = Validations.requireText(provider, "provider");
        if (disbursedAt == null) {
            throw DomainException.validation("disbursedAt is required");
        }

        CustomerOrder order = requireOrder(orderId);
        PreparedPackagePayment prepared = requireInstallmentEligibility(order);
        String idempotencyKey = IDEMPOTENCY_PREFIX + normalizedApplicationCode;
        Optional<ReadPaymentPort.PaymentSource> replay =
                readPaymentPort.findByIdempotencyKey(idempotencyKey);
        if (replay.isPresent()) {
            return requireSameDisbursement(
                    replay.get(),
                    order,
                    normalizedProvider
            );
        }

        Optional<WritePaymentPort.InsertedPayment> inserted = writePaymentPort.insertPending(
                new WritePaymentPort.NewPayment(
                        order.id(),
                        PaymentMethod.INSTALLMENT,
                        normalizedProvider,
                        idempotencyKey,
                        order.totalAmount(),
                        order.currency()
                )
        );
        if (inserted.isEmpty()) {
            ReadPaymentPort.PaymentSource existing = readPaymentPort
                    .findByIdempotencyKey(idempotencyKey)
                    .orElseThrow(() -> DomainException.conflict(
                            "Order already has a live payment"
                    ));
            return requireSameDisbursement(existing, order, normalizedProvider);
        }

        WritePaymentPort.InsertedPayment payment = inserted.get();
        if (writePaymentPort.markPendingPaid(payment.code(), disbursedAt) == 0) {
            throw DomainException.conflict(
                    "Installment payment could not move from PENDING_PAYMENT to PAID"
            );
        }
        couponSettlement.consumeIfPresent(order, disbursedAt);
        ReadPaymentPort.PaymentSource paid = paidPackageActivation.activate(
                order,
                payment.id(),
                prepared,
                disbursedAt,
                Map.of(
                        "installmentApplicationCode", normalizedApplicationCode,
                        "financeProvider", normalizedProvider
                )
        );
        return toActivationRef(paid);
    }

    private PreparedPackagePayment requireInstallmentEligibility(CustomerOrder order) {
        PreparedPackagePayment prepared = paymentPreparation.prepare(order);
        boolean eligibleType = INSTALLMENT_PACKAGE_TYPES.contains(
                prepared.packagePlan().packageType()
        );
        if (!eligibleType || !prepared.packagePlan().installmentAllowed()) {
            throw DomainException.validation(
                    "Installment is only available for eligible QUARTERLY or YEARLY packages"
            );
        }
        return prepared;
    }

    private CustomerOrder requireOrder(long orderId) {
        if (orderId <= 0) {
            throw DomainException.validation("orderId must be positive");
        }
        return readCustomerOrderPort.findById(orderId)
                .orElseThrow(() -> DomainException.notFound("Order not found: " + orderId));
    }

    private static InstallmentActivationRef requireSameDisbursement(
            ReadPaymentPort.PaymentSource existing,
            CustomerOrder order,
            String provider
    ) {
        boolean sameDisbursement = existing.payment().orderId() == order.id()
                && existing.payment().method() == PaymentMethod.INSTALLMENT
                && provider.equals(existing.payment().provider())
                && existing.payment().status() == PaymentStatus.PAID;
        if (!sameDisbursement) {
            throw DomainException.conflict(
                    "Installment application is already associated with another payment"
            );
        }
        return toActivationRef(existing);
    }

    private static InstallmentActivationRef toActivationRef(
            ReadPaymentPort.PaymentSource source
    ) {
        return new InstallmentActivationRef(
                source.payment().code(),
                source.payment().status().name()
        );
    }
}
