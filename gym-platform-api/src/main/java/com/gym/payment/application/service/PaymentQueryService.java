package com.gym.payment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.groupclass.api.ClassPassDirectory;
import com.gym.groupclass.api.ClassPassRef;
import com.gym.payment.application.port.in.GetPaymentUseCase;
import com.gym.payment.application.port.in.SearchPaymentsUseCase;
import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.application.query.GetPaymentQuery;
import com.gym.payment.application.query.SearchPaymentsQuery;
import com.gym.payment.application.view.PaymentDetail;
import com.gym.payment.application.view.PaymentListItem;
import com.gym.payment.domain.OrderType;
import com.gym.payment.domain.PaymentStatus;
import com.gym.pt.api.PtSessionPassDirectory;
import com.gym.pt.api.PtSessionPassRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
class PaymentQueryService implements GetPaymentUseCase, SearchPaymentsUseCase {
    private final ReadPaymentPort readPaymentPort;
    private final BranchDirectory branchDirectory;
    private final ContractDirectory contractDirectory;
    private final ClassPassDirectory classPassDirectory;
    private final PtSessionPassDirectory ptSessionPassDirectory;
    private final BranchAuthorizationService authorizationService;
    private final PaymentDetailAssembler assembler;

    PaymentQueryService(
            ReadPaymentPort readPaymentPort,
            BranchDirectory branchDirectory,
            ContractDirectory contractDirectory,
            ClassPassDirectory classPassDirectory,
            PtSessionPassDirectory ptSessionPassDirectory,
            BranchAuthorizationService authorizationService,
            PaymentDetailAssembler assembler
    ) {
        this.readPaymentPort = readPaymentPort;
        this.branchDirectory = branchDirectory;
        this.contractDirectory = contractDirectory;
        this.classPassDirectory = classPassDirectory;
        this.ptSessionPassDirectory = ptSessionPassDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentDetail handle(GetPaymentQuery query) {
        ReadPaymentPort.PaymentSource source = readPaymentPort.findByCode(query.paymentCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Payment not found: " + query.paymentCode()
                ));
        BranchRef branch = requireBranch(source.branchId());
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.PAYMENT_VIEW
        );
        return assembler.toDetail(source, branch);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PaymentListItem> handle(SearchPaymentsQuery query) {
        BranchRef requestedBranch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Branch not found: " + query.branchCode()
                ));
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                requestedBranch.code(),
                SecurityPermission.PAYMENT_VIEW
        );
        Map<Long, BranchRef> branchCache = new HashMap<>();
        Map<Long, ContractRef> contractCache = new HashMap<>();
        Map<Long, Optional<ClassPassRef>> classPassCache = new HashMap<>();
        Map<Long, Optional<PtSessionPassRef>> ptSessionPassCache = new HashMap<>();
        branchCache.put(requestedBranch.id(), requestedBranch);
        return readPaymentPort.search(new ReadPaymentPort.SearchCriteria(
                        requestedBranch.id(),
                        query.status(),
                        query.paymentMethod(),
                        query.pageIndex(),
                        query.size()
                ))
                .map(source -> toListItem(
                        source,
                        branchCache,
                        contractCache,
                        classPassCache,
                        ptSessionPassCache
                ));
    }

    private PaymentListItem toListItem(
            ReadPaymentPort.PaymentSource source,
            Map<Long, BranchRef> branchCache,
            Map<Long, ContractRef> contractCache,
            Map<Long, Optional<ClassPassRef>> classPassCache,
            Map<Long, Optional<PtSessionPassRef>> ptSessionPassCache
    ) {
        BranchRef branch = branchCache.computeIfAbsent(source.branchId(), this::requireBranch);
        if (source.orderType() == OrderType.PACKAGE && source.contractId() == null) {
            throw DomainException.notFound(
                    "Contract reference is missing for payment: " + source.payment().code()
            );
        }
        ContractRef contract = source.contractId() == null
                ? null
                : contractCache.computeIfAbsent(
                        source.contractId(),
                        this::requireContract
                );
        ClassPassRef classPass = null;
        if (source.orderType() == OrderType.CLASS_PASS) {
            classPass = classPassCache.computeIfAbsent(
                    source.payment().orderId(),
                    classPassDirectory::findBySourceOrderId
            ).orElse(null);
            if (classPass == null && source.payment().status() == PaymentStatus.PAID) {
                throw DomainException.notFound(
                        "Class pass is missing for paid payment: " + source.payment().code()
                );
            }
        }
        PtSessionPassRef ptSessionPass = null;
        if (source.orderType() == OrderType.PT_SESSION) {
            ptSessionPass = ptSessionPassCache.computeIfAbsent(
                    source.payment().orderId(),
                    ptSessionPassDirectory::findBySourceOrderId
            ).orElse(null);
            if (ptSessionPass == null && source.payment().status() == PaymentStatus.PAID) {
                throw DomainException.notFound(
                        "PT session pass is missing for paid payment: "
                                + source.payment().code()
                );
            }
        }
        return new PaymentListItem(
                source.payment().code(),
                source.orderCode(),
                source.orderType().name(),
                branch.code(),
                contract == null ? null : contract.code(),
                classPass == null ? null : classPass.code(),
                ptSessionPass == null ? null : ptSessionPass.code(),
                source.payment().method().name(),
                source.payment().status().name(),
                source.payment().provider(),
                source.payment().providerTransactionId(),
                source.payment().amount(),
                source.payment().currency(),
                source.payment().paidAt(),
                source.payment().createdAt()
        );
    }

    private BranchRef requireBranch(long id) {
        return branchDirectory.findRefById(id)
                .orElseThrow(() -> DomainException.notFound("Branch not found for payment: " + id));
    }

    private ContractRef requireContract(long id) {
        return contractDirectory.findRefById(id)
                .orElseThrow(() -> DomainException.notFound("Contract not found for payment: " + id));
    }
}
