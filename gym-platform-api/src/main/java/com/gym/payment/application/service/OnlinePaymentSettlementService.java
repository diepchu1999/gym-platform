package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.payment.application.command.PaymentCallbackCommand;
import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WritePaymentPort;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.OrderStatus;
import com.gym.payment.domain.PaymentAmountPolicy;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;

@Service
class OnlinePaymentSettlementService {
    private final ReadPaymentPort readPaymentPort;
    private final WritePaymentPort writePaymentPort;
    private final ReadCustomerOrderPort readCustomerOrderPort;
    private final BranchDirectory branchDirectory;
    private final PackagePaymentPreparationService paymentPreparation;
    private final PaidPackageActivationService paidPackageActivation;
    private final PaymentDetailAssembler assembler;
    private final Clock clock;

    OnlinePaymentSettlementService(
            ReadPaymentPort readPaymentPort,
            WritePaymentPort writePaymentPort,
            ReadCustomerOrderPort readCustomerOrderPort,
            BranchDirectory branchDirectory,
            PackagePaymentPreparationService paymentPreparation,
            PaidPackageActivationService paidPackageActivation,
            PaymentDetailAssembler assembler,
            Clock clock
    ) {
        this.readPaymentPort = readPaymentPort;
        this.writePaymentPort = writePaymentPort;
        this.readCustomerOrderPort = readCustomerOrderPort;
        this.branchDirectory = branchDirectory;
        this.paymentPreparation = paymentPreparation;
        this.paidPackageActivation = paidPackageActivation;
        this.assembler = assembler;
        this.clock = clock;
    }

    @Transactional
    public PaymentDetail settle(PaymentCallbackCommand command) {
        ReadPaymentPort.PaymentSource source = requirePayment(command.paymentCode());
        CustomerOrder order = requireOrder(source.payment().orderId());
        requireMatchingCallback(source, order, command);

        if (source.payment().status() != PaymentStatus.PENDING_PAYMENT) {
            return replayCompleted(source, order, command);
        }
        if (command.status() == PaymentStatus.FAILED
                || command.status() == PaymentStatus.EXPIRED) {
            return settleTerminal(source, order, command);
        }

        PreparedPackagePayment prepared;
        try {
            prepared = paymentPreparation.prepare(order);
        } catch (DomainException exception) {
            throw invalidCallback();
        }
        OffsetDateTime activatedAt = OffsetDateTime.now(clock);
        int updated = writePaymentPort.markOnlinePendingPaid(
                source.payment().code(),
                command.provider(),
                command.providerTransactionId(),
                activatedAt
        );
        if (updated == 0) {
            return replayAfterGuardedUpdate(command);
        }
        try {
            ReadPaymentPort.PaymentSource paid = paidPackageActivation.activate(
                    order,
                    source.payment().id(),
                    prepared,
                    activatedAt,
                    Map.of(
                            "provider", command.provider(),
                            "providerTransactionId", command.providerTransactionId()
                    )
            );
            return toDetail(paid);
        } catch (DomainException exception) {
            throw invalidCallback();
        }
    }

    @Transactional(readOnly = true)
    public PaymentDetail replayAfterProviderTransactionConflict(
            PaymentCallbackCommand command
    ) {
        ReadPaymentPort.PaymentSource existing = readPaymentPort.findByProviderTransaction(
                        command.provider(),
                        command.providerTransactionId()
                )
                .orElseThrow(OnlinePaymentSettlementService::invalidCallback);
        CustomerOrder order = requireOrder(existing.payment().orderId());
        requireMatchingCallback(existing, order, command);
        return replayCompleted(existing, order, command);
    }

    private PaymentDetail settleTerminal(
            ReadPaymentPort.PaymentSource source,
            CustomerOrder order,
            PaymentCallbackCommand command
    ) {
        int updated = command.status() == PaymentStatus.FAILED
                ? writePaymentPort.markOnlinePendingFailed(
                        source.payment().code(),
                        command.provider(),
                        command.providerTransactionId()
                )
                : writePaymentPort.markOnlinePendingExpired(
                        source.payment().code(),
                        command.provider(),
                        command.providerTransactionId()
                );
        if (updated == 0) {
            return replayAfterGuardedUpdate(command);
        }
        ReadPaymentPort.PaymentSource completed = requirePayment(source.payment().code());
        return replayCompleted(completed, order, command);
    }

    private PaymentDetail replayAfterGuardedUpdate(PaymentCallbackCommand command) {
        ReadPaymentPort.PaymentSource current = requirePayment(command.paymentCode());
        CustomerOrder order = requireOrder(current.payment().orderId());
        requireMatchingCallback(current, order, command);
        return replayCompleted(current, order, command);
    }

    private PaymentDetail replayCompleted(
            ReadPaymentPort.PaymentSource source,
            CustomerOrder order,
            PaymentCallbackCommand command
    ) {
        boolean sameCompletion = source.payment().status() == command.status()
                && command.provider().equals(source.payment().provider())
                && command.providerTransactionId().equals(
                        source.payment().providerTransactionId()
                );
        boolean validOrderStatus = command.status() != PaymentStatus.PAID
                ? order.status() == OrderStatus.PENDING_PAYMENT
                : order.status() == OrderStatus.PAID;
        if (!sameCompletion || !validOrderStatus) {
            throw invalidCallback();
        }
        return toDetail(source);
    }

    private static void requireMatchingCallback(
            ReadPaymentPort.PaymentSource source,
            CustomerOrder order,
            PaymentCallbackCommand command
    ) {
        if (source.payment().method() != PaymentMethod.ONLINE
                || !command.paymentCode().equals(source.payment().code())
                || !command.provider().equals(source.payment().provider())) {
            throw invalidCallback();
        }
        try {
            PaymentAmountPolicy.requireExactMatch(
                    order.totalAmount(),
                    order.currency(),
                    source.payment().amount(),
                    source.payment().currency()
            );
            PaymentAmountPolicy.requireExactMatch(
                    source.payment().amount(),
                    source.payment().currency(),
                    command.amount(),
                    command.currency()
            );
        } catch (DomainException exception) {
            throw invalidCallback();
        }
    }

    private ReadPaymentPort.PaymentSource requirePayment(String paymentCode) {
        return readPaymentPort.findByCode(paymentCode)
                .orElseThrow(OnlinePaymentSettlementService::invalidCallback);
    }

    private CustomerOrder requireOrder(long orderId) {
        return readCustomerOrderPort.findById(orderId)
                .orElseThrow(OnlinePaymentSettlementService::invalidCallback);
    }

    private BranchRef requireBranch(long branchId) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(OnlinePaymentSettlementService::invalidCallback);
    }

    private PaymentDetail toDetail(ReadPaymentPort.PaymentSource source) {
        try {
            return assembler.toDetail(source, requireBranch(source.branchId()));
        } catch (DomainException exception) {
            throw invalidCallback();
        }
    }

    private static DomainException invalidCallback() {
        return DomainException.validation("Invalid payment callback");
    }
}
