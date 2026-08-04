package com.gym.payment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class PaymentDetailAssembler {
    private final ContractDirectory contractDirectory;

    PaymentDetailAssembler(ContractDirectory contractDirectory) {
        this.contractDirectory = contractDirectory;
    }

    PaymentDetail toDetail(ReadPaymentPort.PaymentSource source, BranchRef branch) {
        ContractRef contract = requireContract(source);
        return new PaymentDetail(
                source.payment().code(),
                source.orderCode(),
                branch.code(),
                branch.name(),
                contract.code(),
                source.payment().method().name(),
                source.payment().status().name(),
                source.payment().provider(),
                source.payment().providerTransactionId(),
                source.payment().amount(),
                source.payment().currency(),
                source.payment().paidAt(),
                source.payment().createdAt(),
                source.payment().updatedAt()
        );
    }

    ContractRef requireContract(ReadPaymentPort.PaymentSource source) {
        if (source.contractId() == null) {
            throw DomainException.notFound(
                    "Contract reference is missing for payment: " + source.payment().code()
            );
        }
        return contractDirectory.findRefById(source.contractId())
                .orElseThrow(() -> DomainException.notFound(
                        "Contract not found for payment: " + source.payment().code()
                ));
    }
}
