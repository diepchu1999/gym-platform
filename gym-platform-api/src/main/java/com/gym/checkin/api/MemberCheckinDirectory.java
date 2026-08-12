package com.gym.checkin.api;

import com.gym.shared.api.PageResponse;

public interface MemberCheckinDirectory {
    PageResponse<MemberCheckinRef> findHistory(long memberId, int pageIndex, int size);
}
