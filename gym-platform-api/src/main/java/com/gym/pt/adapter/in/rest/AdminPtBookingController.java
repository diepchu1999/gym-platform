package com.gym.pt.adapter.in.rest;

import com.gym.pt.adapter.in.rest.request.CancelPtBookingRequest;
import com.gym.pt.adapter.in.rest.request.CreatePtBookingRequest;
import com.gym.pt.adapter.in.rest.request.InterruptPtBookingRequest;
import com.gym.pt.adapter.in.rest.request.ReassignPtTrainerRequest;
import com.gym.pt.adapter.in.rest.response.PtBookingCancellationResponse;
import com.gym.pt.adapter.in.rest.response.PtBookingInterruptionResponse;
import com.gym.pt.adapter.in.rest.response.PtBookingResponse;
import com.gym.pt.application.command.CancelPtBookingCommand;
import com.gym.pt.application.command.CreatePtBookingCommand;
import com.gym.pt.application.command.InterruptPtBookingCommand;
import com.gym.pt.application.command.PtBookingActionCommand;
import com.gym.pt.application.command.ReassignPtTrainerCommand;
import com.gym.pt.application.port.in.CancelPtBookingUseCase;
import com.gym.pt.application.port.in.CreatePtBookingUseCase;
import com.gym.pt.application.port.in.ManagePtBookingInterruptionUseCase;
import com.gym.pt.application.port.in.ManagePtBookingLifecycleUseCase;
import com.gym.pt.application.view.PtBookingCancellationDetail;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/pt")
class AdminPtBookingController {
    private final CreatePtBookingUseCase createBooking;
    private final ManagePtBookingLifecycleUseCase lifecycle;
    private final CancelPtBookingUseCase cancelBooking;
    private final ManagePtBookingInterruptionUseCase interruption;

    AdminPtBookingController(
            CreatePtBookingUseCase createBooking,
            ManagePtBookingLifecycleUseCase lifecycle,
            CancelPtBookingUseCase cancelBooking,
            ManagePtBookingInterruptionUseCase interruption
    ) {
        this.createBooking = createBooking;
        this.lifecycle = lifecycle;
        this.cancelBooking = cancelBooking;
        this.interruption = interruption;
    }

    @PostMapping("/bookings")
    ApiResponse<PtBookingResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreatePtBookingRequest request
    ) {
        return response(
                "PT_BOOKING_CREATED",
                "PT booking created",
                createBooking.handle(CreatePtBookingCommand.from(
                        request.memberCode(),
                        request.branchCode(),
                        request.trainerCode(),
                        request.ptSessionPassCode(),
                        request.startTime(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/bookings/{bookingCode}/check-in")
    ApiResponse<PtBookingResponse> checkIn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "PT_BOOKING_CHECKED_IN",
                "PT booking checked in",
                lifecycle.checkIn(action(bookingCode, jwt))
        );
    }

    @PostMapping("/bookings/{bookingCode}/no-show")
    ApiResponse<PtBookingResponse> markNoShow(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "PT_BOOKING_NO_SHOW",
                "PT booking marked no-show",
                lifecycle.markNoShow(action(bookingCode, jwt))
        );
    }

    @PostMapping("/bookings/{bookingCode}/start")
    ApiResponse<PtBookingResponse> start(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "PT_BOOKING_STARTED",
                "PT booking started",
                lifecycle.start(action(bookingCode, jwt))
        );
    }

    @PostMapping("/bookings/{bookingCode}/complete")
    ApiResponse<PtBookingResponse> complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "PT_BOOKING_COMPLETED",
                "PT booking completed",
                lifecycle.complete(action(bookingCode, jwt))
        );
    }

    @PostMapping("/me/bookings/{bookingCode}/start")
    ApiResponse<PtBookingResponse> startOwn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "OWN_PT_BOOKING_STARTED",
                "Own PT booking started",
                lifecycle.startOwn(action(bookingCode, jwt))
        );
    }

    @PostMapping("/me/bookings/{bookingCode}/complete")
    ApiResponse<PtBookingResponse> completeOwn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return response(
                "OWN_PT_BOOKING_COMPLETED",
                "Own PT booking completed",
                lifecycle.completeOwn(action(bookingCode, jwt))
        );
    }

    @PostMapping("/bookings/{bookingCode}/cancel-member-request")
    ApiResponse<PtBookingCancellationResponse> cancelMemberRequested(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelPtBookingRequest request
    ) {
        return cancellationResponse(cancelBooking.handle(CancelPtBookingCommand.from(
                bookingCode,
                CancelPtBookingCommand.CancellationOrigin.MEMBER,
                request.reason(),
                jwt.getSubject()
        )));
    }

    @PostMapping("/bookings/{bookingCode}/cancel-by-gym")
    ApiResponse<PtBookingCancellationResponse> cancelByGym(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelPtBookingRequest request
    ) {
        return cancellationResponse(cancelBooking.handle(CancelPtBookingCommand.from(
                bookingCode,
                CancelPtBookingCommand.CancellationOrigin.GYM,
                request.reason(),
                jwt.getSubject()
        )));
    }

    @PostMapping("/bookings/{bookingCode}/interrupt")
    ApiResponse<PtBookingInterruptionResponse> interrupt(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody InterruptPtBookingRequest request
    ) {
        return ApiResponse.success(
                "PT_BOOKING_INTERRUPTED",
                "PT booking interruption recorded",
                PtBookingInterruptionResponse.fromDomain(interruption.interrupt(
                        InterruptPtBookingCommand.from(
                                bookingCode,
                                request.reason(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @PostMapping("/bookings/{bookingCode}/reassign-trainer")
    ApiResponse<PtBookingResponse> reassignTrainer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody ReassignPtTrainerRequest request
    ) {
        return response(
                "PT_BOOKING_TRAINER_REASSIGNED",
                "PT booking trainer reassigned",
                interruption.reassignTrainer(ReassignPtTrainerCommand.from(
                        bookingCode,
                        request.replacementTrainerCode(),
                        jwt.getSubject()
                ))
        );
    }

    private static PtBookingActionCommand action(String bookingCode, Jwt jwt) {
        return PtBookingActionCommand.from(bookingCode, jwt.getSubject());
    }

    private static ApiResponse<PtBookingResponse> response(
            String code,
            String message,
            PtBookingDetail detail
    ) {
        return ApiResponse.success(code, message, PtBookingResponse.fromDomain(detail));
    }

    private static ApiResponse<PtBookingCancellationResponse> cancellationResponse(
            PtBookingCancellationDetail detail
    ) {
        return ApiResponse.success(
                "PT_BOOKING_CANCELLED",
                "PT booking cancelled",
                PtBookingCancellationResponse.fromDomain(detail)
        );
    }
}
