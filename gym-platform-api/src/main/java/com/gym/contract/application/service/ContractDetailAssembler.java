package com.gym.contract.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.contract.application.view.ContractDetail;
import com.gym.contract.domain.Contract;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class ContractDetailAssembler {
    private final MemberDirectory memberDirectory;
    private final PackagePlanDirectory packagePlanDirectory;

    ContractDetailAssembler(
            MemberDirectory memberDirectory,
            PackagePlanDirectory packagePlanDirectory
    ) {
        this.memberDirectory = memberDirectory;
        this.packagePlanDirectory = packagePlanDirectory;
    }

    ContractDetail toDetail(Contract contract, BranchRef branch) {
        MemberRef member = memberDirectory.findRefById(contract.memberId())
                .orElseThrow(() -> DomainException.notFound(
                        "Member not found for contract: " + contract.code()
                ));
        PackagePlanRef packagePlan = packagePlanDirectory.findRefById(contract.packagePlanId())
                .orElseThrow(() -> DomainException.notFound(
                        "Package plan not found for contract: " + contract.code()
                ));
        return new ContractDetail(
                contract.code(),
                member.code(),
                member.fullName(),
                packagePlan.code(),
                packagePlan.name(),
                packagePlan.packageType(),
                branch.code(),
                branch.name(),
                contract.status(),
                contract.signedAt(),
                contract.effectiveFrom(),
                contract.effectiveTo(),
                contract.totalAmount(),
                contract.currency(),
                contract.documentUrl(),
                contract.createdAt(),
                contract.updatedAt()
        );
    }
}
