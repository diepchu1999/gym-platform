package com.gym.checkin.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.checkin.api.MemberCheckinDirectory;
import com.gym.checkin.api.MemberCheckinRef;
import com.gym.checkin.application.port.out.ReadCheckinLogPort;
import com.gym.checkin.domain.CheckinLogEntry;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class MemberCheckinQueryService implements MemberCheckinDirectory {
    private final ReadCheckinLogPort readPort;
    private final BranchDirectory branchDirectory;

    MemberCheckinQueryService(ReadCheckinLogPort readPort, BranchDirectory branchDirectory) {
        this.readPort = readPort;
        this.branchDirectory = branchDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MemberCheckinRef> findHistory(long memberId, int pageIndex, int size) {
        if (memberId <= 0 || pageIndex < 0 || size <= 0) {
            throw DomainException.validation("Invalid member check-in history request");
        }
        PageResponse<CheckinLogEntry> page = readPort.listByMemberId(memberId, pageIndex, size);
        Map<Long, BranchRef> branches = branchDirectory.findRefsByIds(
                        page.items().stream().map(CheckinLogEntry::branchId).distinct().toList()
                )
                .stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));

        return page.map(entry -> toRef(entry, branches));
    }

    private static MemberCheckinRef toRef(
            CheckinLogEntry entry,
            Map<Long, BranchRef> branches
    ) {
        BranchRef branch = branches.get(entry.branchId());
        if (branch == null) {
            throw DomainException.notFound("Branch not found for member check-in history");
        }
        return new MemberCheckinRef(
                branch.code(),
                branch.name(),
                entry.checkinType().name(),
                entry.checkinTime(),
                entry.checkinDate(),
                entry.result().name(),
                entry.deniedReason() == null ? null : entry.deniedReason().name()
        );
    }
}
