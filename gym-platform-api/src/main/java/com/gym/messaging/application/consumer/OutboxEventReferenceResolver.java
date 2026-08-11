package com.gym.messaging.application.consumer;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.messaging.application.dispatch.PermanentOutboxDispatchException;
import org.springframework.stereotype.Component;

@Component
class OutboxEventReferenceResolver {
    private final BranchDirectory branchDirectory;
    private final MemberDirectory memberDirectory;

    OutboxEventReferenceResolver(
            BranchDirectory branchDirectory,
            MemberDirectory memberDirectory
    ) {
        this.branchDirectory = branchDirectory;
        this.memberDirectory = memberDirectory;
    }

    ResolvedReferences byIds(String eventType, long branchId, long memberId) {
        BranchRef branch = branchDirectory.findRefById(branchId)
                .orElseThrow(() -> missing(eventType, "branchId", branchId));
        MemberRef member = memberDirectory.findRefById(memberId)
                .orElseThrow(() -> missing(eventType, "memberId", memberId));
        return new ResolvedReferences(branch, member);
    }

    ResolvedReferences byCodes(String eventType, String branchCode, String memberCode) {
        BranchRef branch = branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> missing(eventType, "branchCode", branchCode));
        MemberRef member = memberDirectory.findRefByCode(memberCode)
                .orElseThrow(() -> missing(eventType, "memberCode", memberCode));
        return new ResolvedReferences(branch, member);
    }

    private static PermanentOutboxDispatchException missing(
            String eventType,
            String field,
            Object value
    ) {
        return new PermanentOutboxDispatchException(
                eventType + " references missing " + field + ": " + value
        );
    }

    record ResolvedReferences(BranchRef branch, MemberRef member) {
    }
}
