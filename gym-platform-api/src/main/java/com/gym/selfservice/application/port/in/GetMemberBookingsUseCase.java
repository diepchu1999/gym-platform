package com.gym.selfservice.application.port.in;

import com.gym.selfservice.application.view.MemberBookingView;
import com.gym.shared.api.PageResponse;

public interface GetMemberBookingsUseCase {
    PageResponse<MemberBookingView> findPage(
            String keycloakUserId,
            int pageIndex,
            int size
    );

    MemberBookingView findDetail(String keycloakUserId, String bookingCode);
}
