package com.gym.checkin.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.checkin.application.port.in.ListBranchCheckinsUseCase;
import com.gym.checkin.application.port.in.ListMemberCheckinsUseCase;
import com.gym.checkin.application.port.out.ReadCheckinLogPort;
import com.gym.checkin.application.query.ListBranchCheckinsQuery;
import com.gym.checkin.application.query.ListMemberCheckinsQuery;
import com.gym.checkin.application.view.CheckinHistoryItem;
import com.gym.checkin.domain.CheckinLogEntry;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
class CheckinHistoryQueryService implements ListMemberCheckinsUseCase,
        ListBranchCheckinsUseCase {
    private final ReadCheckinLogPort readCheckinLogPort;
    private final MemberDirectory memberDirectory;
    private final BranchDirectory branchDirectory;

    CheckinHistoryQueryService(
            ReadCheckinLogPort readCheckinLogPort,
            MemberDirectory memberDirectory,
            BranchDirectory branchDirectory
    ) {
        this.readCheckinLogPort = readCheckinLogPort;
        this.memberDirectory = memberDirectory;
        this.branchDirectory = branchDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CheckinHistoryItem> handle(ListMemberCheckinsQuery query) {
        MemberRef member = memberDirectory.findRefByCode(query.memberCode())
                .orElseThrow(() -> DomainException.notFound("Member not found: " + query.memberCode()));

        Map<Long, MemberRef> memberCache = new HashMap<>();
        Map<Long, BranchRef> branchCache = new HashMap<>();
        memberCache.put(member.id(), member);
        return readCheckinLogPort.listByMemberId(member.id(), query.pageIndex(), query.size())
                .map(entry -> toHistoryItem(entry, memberCache, branchCache));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CheckinHistoryItem> handle(ListBranchCheckinsQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.notFound("Branch not found: " + query.branchCode()));

        Map<Long, MemberRef> memberCache = new HashMap<>();
        Map<Long, BranchRef> branchCache = new HashMap<>();
        branchCache.put(branch.id(), branch);
        return readCheckinLogPort.listByBranchId(branch.id(), query.pageIndex(), query.size())
                .map(entry -> toHistoryItem(entry, memberCache, branchCache));
    }

    private CheckinHistoryItem toHistoryItem(
            CheckinLogEntry entry,
            Map<Long, MemberRef> memberCache,
            Map<Long, BranchRef> branchCache
    ) {
        MemberRef member = memberCache.computeIfAbsent(entry.memberId(), this::getMemberRef);
        BranchRef branch = branchCache.computeIfAbsent(entry.branchId(), this::getBranchRef);
        return new CheckinHistoryItem(
                member.code(),
                member.fullName(),
                branch.code(),
                branch.name(),
                entry.checkinType(),
                entry.checkinTime(),
                entry.checkinDate(),
                entry.result(),
                entry.deniedReason(),
                entry.deviceId()
        );
    }

    private MemberRef getMemberRef(long memberId) {
        return memberDirectory.findRefById(memberId)
                .orElseThrow(() -> DomainException.notFound("Member not found for check-in log: " + memberId));
    }

    private BranchRef getBranchRef(long branchId) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.notFound("Branch not found for check-in log: " + branchId));
    }
}
