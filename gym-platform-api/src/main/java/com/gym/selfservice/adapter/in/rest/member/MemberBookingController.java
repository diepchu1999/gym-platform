package com.gym.selfservice.adapter.in.rest.member;

import com.gym.selfservice.application.port.in.GetMemberBookingsUseCase;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/bookings")
class MemberBookingController {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final GetMemberBookingsUseCase getMemberBookings;

    MemberBookingController(GetMemberBookingsUseCase getMemberBookings) {
        this.getMemberBookings = getMemberBookings;
    }

    @GetMapping
    ApiResponse<PageResponse<MemberBookingResponse>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageParams paging = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        return ApiResponse.success(
                "MEMBER_BOOKINGS_FETCHED",
                "Member bookings fetched",
                getMemberBookings.findPage(jwt.getSubject(), paging.pageIndex(), paging.size())
                        .map(MemberBookingResponse::from)
        );
    }

    @GetMapping("/{bookingCode}")
    ApiResponse<MemberBookingResponse> detail(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return ApiResponse.success(
                "MEMBER_BOOKING_FETCHED",
                "Member booking fetched",
                MemberBookingResponse.from(
                        getMemberBookings.findDetail(jwt.getSubject(), bookingCode)
                )
        );
    }
}
