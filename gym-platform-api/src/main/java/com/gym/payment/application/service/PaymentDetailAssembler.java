package com.gym.payment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.groupclass.api.ClassPassDirectory;
import com.gym.groupclass.api.ClassPassRef;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.shared.error.DomainException;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.PaymentStatus;
import com.gym.pt.api.PtSessionPassDirectory;
import com.gym.pt.api.PtSessionPassRef;
import org.springframework.stereotype.Component;

@Component
class PaymentDetailAssembler {
    private final ContractDirectory contractDirectory;
    private final ClassPassDirectory classPassDirectory;
    private final PtSessionPassDirectory ptSessionPassDirectory;

    PaymentDetailAssembler(
            ContractDirectory contractDirectory,
            ClassPassDirectory classPassDirectory,
            PtSessionPassDirectory ptSessionPassDirectory
    ) {
        this.contractDirectory = contractDirectory;
        this.classPassDirectory = classPassDirectory;
        this.ptSessionPassDirectory = ptSessionPassDirectory;
    }

    PaymentDetail toDetail(ReadPaymentPort.PaymentSource source, BranchRef branch) {
        String contractCode = contractCode(source);
        String classPassCode = classPassCode(source);
        String ptSessionPassCode = ptSessionPassCode(source);
        return new PaymentDetail(
                source.payment().code(),
                source.orderCode(),
                branch.code(),
                branch.name(),
                contractCode,
                classPassCode,
                ptSessionPassCode,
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

    private String contractCode(ReadPaymentPort.PaymentSource source) {
        if (source.contractId() == null) {
            if (source.orderType() == OrderType.PACKAGE) {
                throw DomainException.notFound(
                        "Contract reference is missing for payment: "
                                + source.payment().code()
                );
            }
            return null;
        }
        return contractDirectory.findRefById(source.contractId())
                .map(ContractRef::code)
                .orElseThrow(() -> DomainException.notFound(
                        "Contract not found for payment: " + source.payment().code()
                ));
    }

    private String classPassCode(ReadPaymentPort.PaymentSource source) {
        if (source.orderType() != OrderType.CLASS_PASS) {
            return null;
        }
        ClassPassRef classPass = classPassDirectory.findBySourceOrderId(
                        source.payment().orderId()
                )
                .orElse(null);
        if (classPass == null && source.payment().status() == PaymentStatus.PAID) {
            throw DomainException.notFound(
                    "Class pass is missing for paid payment: " + source.payment().code()
            );
        }
        return classPass == null ? null : classPass.code();
    }

    private String ptSessionPassCode(ReadPaymentPort.PaymentSource source) {
        if (source.orderType() != OrderType.PT_SESSION) {
            return null;
        }
        PtSessionPassRef sessionPass = ptSessionPassDirectory.findBySourceOrderId(
                        source.payment().orderId()
                )
                .orElse(null);
        if (sessionPass == null && source.payment().status() == PaymentStatus.PAID) {
            throw DomainException.notFound(
                    "PT session pass is missing for paid payment: "
                            + source.payment().code()
            );
        }
        return sessionPass == null ? null : sessionPass.code();
    }
}
