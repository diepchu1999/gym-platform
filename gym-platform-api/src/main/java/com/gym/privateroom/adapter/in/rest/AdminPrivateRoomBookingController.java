package com.gym.privateroom.adapter.in.rest;

import com.gym.privateroom.adapter.in.rest.request.CancelPrivateRoomBookingRequest;
import com.gym.privateroom.adapter.in.rest.request.CreatePrivateRoomBookingRequest;
import com.gym.privateroom.adapter.in.rest.request.InterruptPrivateRoomBookingRequest;
import com.gym.privateroom.adapter.in.rest.response.PrivateRoomBookingCancellationResponse;
import com.gym.privateroom.adapter.in.rest.response.PrivateRoomBookingInterruptionResponse;
import com.gym.privateroom.adapter.in.rest.response.PrivateRoomBookingResponse;
import com.gym.privateroom.application.command.CancelPrivateRoomBookingCommand;
import com.gym.privateroom.application.command.CreatePrivateRoomBookingCommand;
import com.gym.privateroom.application.command.InterruptPrivateRoomBookingCommand;
import com.gym.privateroom.application.command.PrivateRoomBookingActionCommand;
import com.gym.privateroom.application.port.in.CancelPrivateRoomBookingUseCase;
import com.gym.privateroom.application.port.in.CreatePrivateRoomBookingUseCase;
import com.gym.privateroom.application.port.in.InterruptPrivateRoomBookingUseCase;
import com.gym.privateroom.application.port.in.ManagePrivateRoomBookingLifecycleUseCase;
import com.gym.privateroom.application.view.PrivateRoomBookingDetail;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/private-rooms/bookings")
class AdminPrivateRoomBookingController {
    private final CreatePrivateRoomBookingUseCase createBooking;
    private final ManagePrivateRoomBookingLifecycleUseCase lifecycle;
    private final CancelPrivateRoomBookingUseCase cancelBooking;
    private final InterruptPrivateRoomBookingUseCase interruptBooking;

    AdminPrivateRoomBookingController(
            CreatePrivateRoomBookingUseCase createBooking,
            ManagePrivateRoomBookingLifecycleUseCase lifecycle,
            CancelPrivateRoomBookingUseCase cancelBooking,
            InterruptPrivateRoomBookingUseCase interruptBooking
    ) {
        this.createBooking = createBooking;
        this.lifecycle = lifecycle;
        this.cancelBooking = cancelBooking;
        this.interruptBooking = interruptBooking;
    }

    @PostMapping
    ApiResponse<PrivateRoomBookingResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreatePrivateRoomBookingRequest request
    ) {
        return bookingResponse(
                "PRIVATE_ROOM_BOOKING_CREATED",
                "Private-room booking created",
                createBooking.handle(CreatePrivateRoomBookingCommand.from(
                        request.memberCode(),
                        request.branchCode(),
                        request.privateRoomCode(),
                        request.startTime(),
                        request.endTime(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/{bookingCode}/check-in")
    ApiResponse<PrivateRoomBookingResponse> checkIn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return bookingResponse(
                "PRIVATE_ROOM_BOOKING_CHECKED_IN",
                "Private-room booking checked in",
                lifecycle.checkIn(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/no-show")
    ApiResponse<PrivateRoomBookingResponse> markNoShow(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return bookingResponse(
                "PRIVATE_ROOM_BOOKING_NO_SHOW",
                "Private-room booking marked no-show",
                lifecycle.markNoShow(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/start")
    ApiResponse<PrivateRoomBookingResponse> start(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return bookingResponse(
                "PRIVATE_ROOM_BOOKING_STARTED",
                "Private-room booking started",
                lifecycle.start(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/complete")
    ApiResponse<PrivateRoomBookingResponse> complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return bookingResponse(
                "PRIVATE_ROOM_BOOKING_COMPLETED",
                "Private-room booking completed",
                lifecycle.complete(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/cancel-member-request")
    ApiResponse<PrivateRoomBookingCancellationResponse> cancelMemberRequested(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelPrivateRoomBookingRequest request
    ) {
        return cancellationResponse(cancelBooking.handle(
                CancelPrivateRoomBookingCommand.from(
                        bookingCode,
                        "MEMBER",
                        request.reason(),
                        jwt.getSubject()
                )
        ));
    }

    @PostMapping("/{bookingCode}/cancel-by-gym")
    ApiResponse<PrivateRoomBookingCancellationResponse> cancelByGym(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelPrivateRoomBookingRequest request
    ) {
        return cancellationResponse(cancelBooking.handle(
                CancelPrivateRoomBookingCommand.from(
                        bookingCode,
                        "GYM",
                        request.reason(),
                        jwt.getSubject()
                )
        ));
    }

    @PostMapping("/{bookingCode}/interrupt")
    ApiResponse<PrivateRoomBookingInterruptionResponse> interrupt(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody InterruptPrivateRoomBookingRequest request
    ) {
        return ApiResponse.success(
                "PRIVATE_ROOM_BOOKING_INTERRUPTED",
                "Private-room booking interruption recorded",
                PrivateRoomBookingInterruptionResponse.fromDomain(
                        interruptBooking.handle(InterruptPrivateRoomBookingCommand.from(
                                bookingCode,
                                request.reason(),
                                jwt.getSubject()
                        ))
                )
        );
    }

    private static PrivateRoomBookingActionCommand action(String bookingCode, Jwt jwt) {
        return PrivateRoomBookingActionCommand.from(bookingCode, jwt.getSubject());
    }

    private static ApiResponse<PrivateRoomBookingResponse> bookingResponse(
            String code,
            String message,
            PrivateRoomBookingDetail detail
    ) {
        return ApiResponse.success(
                code,
                message,
                PrivateRoomBookingResponse.fromDomain(detail)
        );
    }

    private static ApiResponse<PrivateRoomBookingCancellationResponse> cancellationResponse(
            com.gym.privateroom.application.view.PrivateRoomBookingCancellationDetail detail
    ) {
        return ApiResponse.success(
                "PRIVATE_ROOM_BOOKING_CANCELLED",
                "Private-room booking cancelled",
                PrivateRoomBookingCancellationResponse.fromDomain(detail)
        );
    }
}
