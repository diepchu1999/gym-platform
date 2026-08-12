package com.gym.massage.adapter.in.rest;

import com.gym.massage.adapter.in.rest.request.CancelMassageBookingRequest;
import com.gym.massage.adapter.in.rest.request.CreateMassageBookingRequest;
import com.gym.massage.adapter.in.rest.request.InterruptMassageBookingRequest;
import com.gym.massage.adapter.in.rest.response.MassageBookingCancellationResponse;
import com.gym.massage.adapter.in.rest.response.MassageBookingResponse;
import com.gym.massage.adapter.in.rest.response.MassageBookingInterruptionResponse;
import com.gym.massage.application.command.CancelMassageBookingCommand;
import com.gym.massage.application.command.CreateMassageBookingCommand;
import com.gym.massage.application.command.MassageBookingActionCommand;
import com.gym.massage.application.command.InterruptMassageBookingCommand;
import com.gym.massage.application.port.in.CancelMassageBookingUseCase;
import com.gym.massage.application.port.in.CreateMassageBookingUseCase;
import com.gym.massage.application.port.in.ManageMassageBookingLifecycleUseCase;
import com.gym.massage.application.port.in.InterruptMassageBookingUseCase;
import com.gym.massage.application.view.MassageBookingDetail;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/massage/bookings")
class AdminMassageBookingController {
    private final CreateMassageBookingUseCase createBooking;
    private final ManageMassageBookingLifecycleUseCase lifecycle;
    private final CancelMassageBookingUseCase cancelBooking;
    private final InterruptMassageBookingUseCase interruptBooking;

    AdminMassageBookingController(
            CreateMassageBookingUseCase createBooking,
            ManageMassageBookingLifecycleUseCase lifecycle,
            CancelMassageBookingUseCase cancelBooking,
            InterruptMassageBookingUseCase interruptBooking
    ) {
        this.createBooking = createBooking;
        this.lifecycle = lifecycle;
        this.cancelBooking = cancelBooking;
        this.interruptBooking = interruptBooking;
    }

    @PostMapping
    ApiResponse<MassageBookingResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateMassageBookingRequest request
    ) {
        return response(
                "MASSAGE_BOOKING_CREATED",
                "Massage booking created",
                createBooking.handle(CreateMassageBookingCommand.from(
                        request.memberCode(),
                        request.branchCode(),
                        request.serviceCode(),
                        request.roomCode(),
                        request.massageStaffEmployeeCode(),
                        request.startTime(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/{bookingCode}/check-in")
    ApiResponse<MassageBookingResponse> checkIn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "MASSAGE_BOOKING_CHECKED_IN",
                "Massage booking checked in",
                lifecycle.checkIn(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/no-show")
    ApiResponse<MassageBookingResponse> noShow(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "MASSAGE_BOOKING_NO_SHOW",
                "Massage booking marked no-show",
                lifecycle.markNoShow(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/start")
    ApiResponse<MassageBookingResponse> start(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "MASSAGE_BOOKING_STARTED",
                "Massage booking started",
                lifecycle.start(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/complete")
    ApiResponse<MassageBookingResponse> complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "MASSAGE_BOOKING_COMPLETED",
                "Massage booking completed",
                lifecycle.complete(action(bookingCode, jwt))
        );
    }

    @PostMapping("/{bookingCode}/interrupt")
    ApiResponse<MassageBookingInterruptionResponse> interrupt(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody InterruptMassageBookingRequest request
    ) {
        return ApiResponse.success(
                "MASSAGE_BOOKING_INTERRUPTED",
                "Massage booking interruption recorded",
                MassageBookingInterruptionResponse.fromDomain(interruptBooking.handle(
                        InterruptMassageBookingCommand.from(
                                bookingCode,
                                request.reason(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @PostMapping("/{bookingCode}/cancel-member-request")
    ApiResponse<MassageBookingCancellationResponse> cancelMemberRequested(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelMassageBookingRequest request
    ) {
        return cancellation(cancelBooking.handle(CancelMassageBookingCommand.from(
                bookingCode,
                "MEMBER",
                request.reason(),
                jwt.getSubject()
        )));
    }

    @PostMapping("/{bookingCode}/cancel-by-gym")
    ApiResponse<MassageBookingCancellationResponse> cancelByGym(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelMassageBookingRequest request
    ) {
        return cancellation(cancelBooking.handle(CancelMassageBookingCommand.from(
                bookingCode,
                "GYM",
                request.reason(),
                jwt.getSubject()
        )));
    }

    private static MassageBookingActionCommand action(String bookingCode, Jwt jwt) {
        return MassageBookingActionCommand.from(bookingCode, jwt.getSubject());
    }

    private static ApiResponse<MassageBookingResponse> response(
            String code,
            String message,
            MassageBookingDetail detail
    ) {
        return ApiResponse.success(code, message, MassageBookingResponse.fromDomain(detail));
    }

    private static ApiResponse<MassageBookingCancellationResponse> cancellation(
            com.gym.massage.application.view.MassageBookingCancellationDetail detail
    ) {
        return ApiResponse.success(
                "MASSAGE_BOOKING_CANCELLED",
                "Massage booking cancelled",
                MassageBookingCancellationResponse.fromDomain(detail)
        );
    }
}
