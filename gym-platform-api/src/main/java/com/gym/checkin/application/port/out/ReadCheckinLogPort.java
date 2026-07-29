package com.gym.checkin.application.port.out;

import com.gym.checkin.domain.CheckinLogEntry;
import com.gym.shared.api.PageResponse;

public interface ReadCheckinLogPort {
    PageResponse<CheckinLogEntry> listByMemberId(long memberId, int pageIndex, int size);

    PageResponse<CheckinLogEntry> listByBranchId(long branchId, int pageIndex, int size);
}
