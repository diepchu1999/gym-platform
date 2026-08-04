package com.gym.contract.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.contract.api.ContractDirectory;
import com.gym.contract.api.ContractRef;
import com.gym.contract.application.port.in.GetContractUseCase;
import com.gym.contract.application.port.out.ReadContractPort;
import com.gym.contract.application.query.GetContractQuery;
import com.gym.contract.application.view.ContractDetail;
import com.gym.contract.domain.Contract;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
class ContractQueryService implements GetContractUseCase, ContractDirectory {
    private final ReadContractPort readContractPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final ContractDetailAssembler assembler;

    ContractQueryService(
            ReadContractPort readContractPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            ContractDetailAssembler assembler
    ) {
        this.readContractPort = readContractPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public ContractDetail handle(GetContractQuery query) {
        Contract contract = findRequiredByCode(query.contractCode());
        BranchRef branch = findRequiredBranch(contract);
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.ORDER_VIEW
        );
        return assembler.toDetail(contract, branch);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContractRef> findRefById(long id) {
        return readContractPort.findById(id).map(ContractQueryService::toRef);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ContractRef> findRefByCode(String code) {
        String normalizedCode = Validations.requireText(code, "code");
        return readContractPort.findByCode(normalizedCode).map(ContractQueryService::toRef);
    }

    private Contract findRequiredByCode(String code) {
        return readContractPort.findByCode(code)
                .orElseThrow(() -> DomainException.notFound("Contract not found: " + code));
    }

    private BranchRef findRequiredBranch(Contract contract) {
        return branchDirectory.findRefById(contract.saleBranchId())
                .orElseThrow(() -> DomainException.notFound(
                        "Sale branch not found for contract: " + contract.code()
                ));
    }

    static ContractRef toRef(Contract contract) {
        return new ContractRef(
                contract.id(),
                contract.code(),
                contract.memberId(),
                contract.packagePlanId(),
                contract.saleBranchId(),
                contract.status().name(),
                contract.signedAt(),
                contract.effectiveFrom(),
                contract.effectiveTo(),
                contract.totalAmount(),
                contract.currency()
        );
    }
}
