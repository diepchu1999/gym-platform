package com.gym.contract.application.service;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.api.AuditRecorder;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractProvisioning;
import com.gym.contract.api.ContractActivation;
import com.gym.contract.api.ContractRef;
import com.gym.contract.application.command.SignContractCommand;
import com.gym.contract.application.port.in.SignContractUseCase;
import com.gym.contract.application.port.out.ReadContractPort;
import com.gym.contract.application.port.out.WriteContractPort;
import com.gym.contract.application.view.ContractDetail;
import com.gym.contract.domain.Contract;
import com.gym.contract.domain.ContractStatus;
import com.gym.messaging.api.OutboxRecorder;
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
import java.util.Map;

@Service
class ContractCommandService implements SignContractUseCase, ContractProvisioning, ContractActivation {
    private static final int MONEY_PRECISION = 14;
    private static final int MONEY_SCALE = 2;

    private final ReadContractPort readContractPort;
    private final WriteContractPort writeContractPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final ContractDetailAssembler assembler;
    private final OutboxRecorder outboxRecorder;
    private final AuditRecorder auditRecorder;
    private final Clock clock;

    ContractCommandService(
            ReadContractPort readContractPort,
            WriteContractPort writeContractPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            ContractDetailAssembler assembler,
            OutboxRecorder outboxRecorder,
            AuditRecorder auditRecorder,
            Clock clock
    ) {
        this.readContractPort = readContractPort;
        this.writeContractPort = writeContractPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
        this.outboxRecorder = outboxRecorder;
        this.auditRecorder = auditRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ContractRef createPendingSignatureForPackagePurchase(
            long memberId,
            long packagePlanId,
            long saleBranchId,
            BigDecimal totalAmount,
            String currency
    ) {
        requirePositiveId(memberId, "memberId");
        requirePositiveId(packagePlanId, "packagePlanId");
        requirePositiveId(saleBranchId, "saleBranchId");
        BigDecimal normalizedAmount = requireMoney(totalAmount);
        String normalizedCurrency = requireCurrency(currency);

        WriteContractPort.InsertedContract inserted = writeContractPort.insert(
                new WriteContractPort.NewContract(
                        memberId,
                        packagePlanId,
                        saleBranchId,
                        normalizedAmount,
                        normalizedCurrency
                ));
        int updated = writeContractPort.moveDraftToPendingSignature(inserted.code());
        if (updated == 0) {
            throw DomainException.conflict("Contract could not move from DRAFT to PENDING_SIGNATURE");
        }
        Contract contract = readContractPort.findById(inserted.id())
                .orElseThrow(() -> DomainException.notFound(
                        "Contract could not be reloaded after creation: " + inserted.code()
                ));
        return ContractQueryService.toRef(contract);
    }

    @Override
    @Transactional
    public ContractRef activateAfterPayment(
            long contractId,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        requirePositiveId(contractId, "contractId");
        if (effectiveFrom == null || effectiveTo == null || !effectiveTo.isAfter(effectiveFrom)) {
            throw DomainException.validation("Contract effective period is invalid");
        }

        Contract contract = readContractPort.findById(contractId)
                .orElseThrow(() -> DomainException.notFound("Contract not found: " + contractId));
        if (contract.status() == ContractStatus.ACTIVE) {
            requireSameEffectivePeriod(contract, effectiveFrom, effectiveTo);
            return ContractQueryService.toRef(contract);
        }
        if (contract.status() != ContractStatus.PENDING_SIGNATURE || contract.signedAt() == null) {
            throw DomainException.validation("Contract must be signed before payment activation");
        }

        if (writeContractPort.activateSignedPendingContract(
                contract.code(),
                effectiveFrom,
                effectiveTo
        ) == 0) {
            throw DomainException.conflict(
                    "Contract could not move from signed PENDING_SIGNATURE to ACTIVE"
            );
        }
        Contract activated = readContractPort.findById(contract.id())
                .orElseThrow(() -> DomainException.notFound(
                        "Contract could not be reloaded after activation: " + contract.code()
                ));
        outboxRecorder.record(
                "contract",
                activated.id(),
                "ContractActivated",
                Map.of(
                        "eventVersion", 1,
                        "contractCode", activated.code(),
                        "totalAmount", activated.totalAmount(),
                        "currency", activated.currency(),
                        "effectiveFrom", effectiveFrom.toString(),
                        "effectiveTo", effectiveTo.toString()
                )
        );
        return ContractQueryService.toRef(activated);
    }

    @Override
    @Transactional
    public ContractDetail handle(SignContractCommand command) {
        Contract contract = readContractPort.findByCode(command.contractCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Contract not found: " + command.contractCode()
                ));
        BranchRef branch = branchDirectory.findRefById(contract.saleBranchId())
                .orElseThrow(() -> DomainException.notFound(
                        "Sale branch not found for contract: " + contract.code()
                ));
        StaffPrincipalRef principal = authorizationService.requireBranchPermission(
                command.keycloakUserId(),
                branch.code(),
                SecurityPermission.PACKAGE_SELL
        );

        int updated = writeContractPort.signPendingContract(
                contract.code(),
                OffsetDateTime.now(clock)
        );
        if (updated == 0) {
            throw DomainException.conflict(
                    "Contract must be unsigned and PENDING_SIGNATURE before signing"
            );
        }
        Contract signed = readContractPort.findById(contract.id())
                .orElseThrow(() -> DomainException.notFound(
                        "Contract could not be reloaded after signing: " + contract.code()
                ));
        auditRecorder.record(AuditRecord.staffAction(
                principal,
                "CONTRACT_SIGNATURE_CONFIRMED",
                "CONTRACT",
                signed.id(),
                signed.code(),
                branch.id(),
                new ContractSignatureSnapshot(contract.status(), contract.signedAt()),
                new ContractSignatureSnapshot(signed.status(), signed.signedAt())
        ));
        return assembler.toDetail(signed, branch);
    }

    private static void requirePositiveId(long value, String field) {
        if (value <= 0) {
            throw DomainException.validation(field + " must be positive");
        }
    }

    private static BigDecimal requireMoney(BigDecimal amount) {
        if (amount == null || amount.signum() < 0) {
            throw DomainException.validation("totalAmount must be >= 0");
        }
        BigDecimal normalized;
        try {
            normalized = amount.setScale(MONEY_SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw DomainException.validation("totalAmount must have at most 2 decimal places");
        }
        if (normalized.precision() > MONEY_PRECISION) {
            throw DomainException.validation("totalAmount exceeds NUMERIC(14,2)");
        }
        return normalized;
    }

    private static String requireCurrency(String currency) {
        if (currency == null || !currency.matches("^[A-Z]{3}$")) {
            throw DomainException.validation("currency must be a 3-letter ISO code");
        }
        return currency;
    }

    private static void requireSameEffectivePeriod(
            Contract contract,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        if (contract.effectiveFrom() == null
                || contract.effectiveTo() == null
                || !contract.effectiveFrom().isEqual(effectiveFrom)
                || !contract.effectiveTo().isEqual(effectiveTo)) {
            throw DomainException.conflict(
                    "Contract is already ACTIVE with a different effective period"
            );
        }
    }

    private record ContractSignatureSnapshot(
            ContractStatus status,
            OffsetDateTime signedAt
    ) {
    }
}
