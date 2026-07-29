package com.gym.kyc.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Component;

@Component
class KycMemberResolver {
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;

    KycMemberResolver(MemberDirectory memberDirectory, BranchDirectory branchDirectory) {
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
    }

    KycMemberContext byCode(String memberCode) {
        MemberRef member = memberDirectory.findRefByCode(memberCode)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + memberCode));
        return context(member);
    }

    KycMemberContext byId(long memberId) {
        MemberRef member = memberDirectory.findRefById(memberId)
                .orElseThrow(() -> DomainException.notFound("Member not found: " + memberId));
        return context(member);
    }

    private KycMemberContext context(MemberRef member) {
        BranchRef branch = branchDirectory.findRefById(member.homeBranchId())
                .orElseThrow(() -> DomainException.notFound(
                        "Home branch not found for member: " + member.code()
                ));
        return new KycMemberContext(member, branch);
    }

    record KycMemberContext(MemberRef member, BranchRef homeBranch) {
    }
}
