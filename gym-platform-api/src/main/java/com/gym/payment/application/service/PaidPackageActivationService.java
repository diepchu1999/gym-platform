package com.gym.payment.application.service;

import com.gym.contract.api.ContractActivation;
import com.gym.contract.api.ContractRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.membership.api.ActivatedMembershipRef;
import com.gym.membership.api.MembershipProvisioning;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.port.out.WriteCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@Component
class PaidPackageActivationService {
    private final WriteCustomerOrderPort writeCustomerOrderPort;
    private final ReadPaymentPort readPaymentPort;
    private final ContractActivation contractActivation;
    private final MembershipProvisioning membershipProvisioning;
    private final OutboxRecorder outboxRecorder;

    PaidPackageActivationService(
            WriteCustomerOrderPort writeCustomerOrderPort,
            ReadPaymentPort readPaymentPort,
            ContractActivation contractActivation,
            MembershipProvisioning membershipProvisioning,
            OutboxRecorder outboxRecorder
    ) {
        this.writeCustomerOrderPort = writeCustomerOrderPort;
        this.readPaymentPort = readPaymentPort;
        this.contractActivation = contractActivation;
        this.membershipProvisioning = membershipProvisioning;
        this.outboxRecorder = outboxRecorder;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    ReadPaymentPort.PaymentSource activate(
            CustomerOrder order,
            long paymentId,
            PreparedPackagePayment prepared,
            OffsetDateTime activatedAt,
            Map<String, ?> additionalEventFields
    ) {
        ActivationPeriod period = ActivationPeriod.from(
                activatedAt,
                prepared.packagePlan().durationDays()
        );
        if (writeCustomerOrderPort.markPendingPaid(order.code(), paymentId) == 0) {
            throw DomainException.conflict(
                    "Order could not move from PENDING_PAYMENT to PAID"
            );
        }

        ContractRef activatedContract = contractActivation.activateAfterPayment(
                prepared.contract().id(),
                period.effectiveFrom(),
                period.effectiveTo()
        );
        ActivatedMembershipRef membership = membershipProvisioning.activatePaidContract(
                order.memberId(),
                prepared.packagePlan().id(),
                activatedContract.id(),
                activatedContract.code(),
                order.branchId(),
                period.effectiveFrom(),
                period.effectiveTo()
        );
        ReadPaymentPort.PaymentSource paid = readPaymentPort.findById(paymentId)
                .orElseThrow(() -> DomainException.notFound(
                        "Payment could not be reloaded after activation: " + paymentId
                ));

        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("paymentCode", paid.payment().code());
        payload.put("orderCode", order.code());
        payload.put("contractCode", activatedContract.code());
        payload.put("membershipCode", membership.code());
        payload.put("paymentMethod", paid.payment().method().name());
        payload.put("amount", paid.payment().amount());
        payload.put("currency", paid.payment().currency());
        payload.put("paidAt", activatedAt.toString());
        payload.put("effectiveFrom", period.effectiveFrom().toString());
        payload.put("effectiveTo", period.effectiveTo().toString());
        payload.putAll(additionalEventFields);
        outboxRecorder.record(
                "payment",
                paid.payment().id(),
                "PaymentPaid",
                payload
        );
        return paid;
    }
}
