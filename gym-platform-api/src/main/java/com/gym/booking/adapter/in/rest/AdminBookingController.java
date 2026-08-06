package com.gym.booking.adapter.in.rest;

import com.gym.booking.adapter.in.rest.request.CreateBookingRequest;
import com.gym.booking.adapter.in.rest.request.CancelBookingRequest;
import com.gym.booking.adapter.in.rest.request.InterruptBookingRequest;
import com.gym.booking.adapter.in.rest.request.ReassignBookingResourceRequest;
import com.gym.booking.adapter.in.rest.response.BookingActionResponse;
import com.gym.booking.adapter.in.rest.response.BookingCancellationResponse;
import com.gym.booking.adapter.in.rest.response.BookingDetailResponse;
import com.gym.booking.adapter.in.rest.response.BookingListItemResponse;
import com.gym.booking.adapter.in.rest.response.BookingInterruptionResponse;
import com.gym.booking.adapter.in.rest.response.BookingResourceReassignmentResponse;
import com.gym.booking.adapter.in.rest.response.CreatedBookingResponse;
import com.gym.booking.application.command.BookingActionCommand;
import com.gym.booking.application.command.CancelBookingCommand;
import com.gym.booking.application.command.CreateBookingCommand;
import com.gym.booking.application.command.InterruptBookingCommand;
import com.gym.booking.application.command.ReassignBookingResourceCommand;
import com.gym.booking.application.port.in.CreateBookingUseCase;
import com.gym.booking.application.port.in.GetBookingCalendarUseCase;
import com.gym.booking.application.port.in.GetBookingUseCase;
import com.gym.booking.application.port.in.ManageBookingInterruptionUseCase;
import com.gym.booking.application.port.in.ManageBookingLifecycleUseCase;
import com.gym.booking.application.port.in.SearchBookingsUseCase;
import com.gym.booking.application.query.BookingCalendarQuery;
import com.gym.booking.application.query.GetBookingQuery;
import com.gym.booking.application.query.SearchBookingsQuery;
import com.gym.booking.application.view.BookingActionDetail;
import com.gym.booking.application.view.BookingCancellationDetail;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.ListResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/bookings")
class AdminBookingController {
    private final CreateBookingUseCase createBooking;
    private final ManageBookingLifecycleUseCase lifecycle;
    private final ManageBookingInterruptionUseCase interruption;
    private final GetBookingUseCase getBooking;
    private final SearchBookingsUseCase searchBookings;
    private final GetBookingCalendarUseCase getBookingCalendar;

    AdminBookingController(
            CreateBookingUseCase createBooking,
            ManageBookingLifecycleUseCase lifecycle,
            ManageBookingInterruptionUseCase interruption,
            GetBookingUseCase getBooking,
            SearchBookingsUseCase searchBookings,
            GetBookingCalendarUseCase getBookingCalendar
    ) {
        this.createBooking = createBooking;
        this.lifecycle = lifecycle;
        this.interruption = interruption;
        this.getBooking = getBooking;
        this.searchBookings = searchBookings;
        this.getBookingCalendar = getBookingCalendar;
    }

    @GetMapping("/{bookingCode}")
    ApiResponse<BookingDetailResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return ApiResponse.success(
                "BOOKING_FETCHED",
                "Booking fetched",
                BookingDetailResponse.fromDomain(
                        getBooking.handle(GetBookingQuery.from(bookingCode, jwt.getSubject()))
                )
        );
    }

    @GetMapping
    ApiResponse<PageResponse<BookingListItemResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String memberCode,
            @RequestParam(required = false) String bookingType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String fromTime,
            @RequestParam(required = false) String toTime,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) Long resourceId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<BookingListItemResponse> result = searchBookings.handle(
                        SearchBookingsQuery.from(
                                branchCode,
                                memberCode,
                                bookingType,
                                status,
                                fromTime,
                                toTime,
                                resourceType,
                                resourceId,
                                jwt.getSubject(),
                                page,
                                size
                        )
                )
                .map(BookingListItemResponse::fromDomain);
        return ApiResponse.success("BOOKINGS_SEARCHED", "Bookings fetched", result);
    }

    @GetMapping("/calendar")
    ApiResponse<ListResponse<BookingListItemResponse>> calendar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String memberCode,
            @RequestParam(required = false) String bookingType,
            @RequestParam(required = false) String status,
            @RequestParam String fromTime,
            @RequestParam String toTime,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) Long resourceId
    ) {
        ListResponse<BookingListItemResponse> result = ListResponse.of(
                getBookingCalendar.handle(BookingCalendarQuery.from(
                                branchCode,
                                memberCode,
                                bookingType,
                                status,
                                fromTime,
                                toTime,
                                resourceType,
                                resourceId,
                                jwt.getSubject()
                        ))
                        .stream()
                        .map(BookingListItemResponse::fromDomain)
                        .toList()
        );
        return ApiResponse.success("BOOKING_CALENDAR_FETCHED", "Booking calendar fetched", result);
    }

    @PostMapping
    ApiResponse<CreatedBookingResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateBookingRequest request
    ) {
        CreateBookingCommand command = CreateBookingCommand.from(
                request.memberCode(),
                request.branchCode(),
                request.bookingType(),
                request.startTime(),
                request.endTime(),
                request.resources() == null ? null : request.resources().stream()
                                .map(resource -> resource == null
                                        ? null
                                        : new CreateBookingCommand.ResourceInput(
                                                resource.resourceType(),
                                                resource.resourceId()
                                        ))
                                .toList(),
                jwt.getSubject()
        );
        return ApiResponse.success(
                "BOOKING_CREATED",
                "Booking reservation created",
                CreatedBookingResponse.fromDomain(createBooking.handle(command))
        );
    }

    @PostMapping("/{bookingCode}/check-in")
    ApiResponse<BookingActionResponse> checkIn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return actionResponse(
                "BOOKING_CHECKED_IN",
                "Booking checked in",
                lifecycle.checkIn(BookingActionCommand.from(bookingCode, jwt.getSubject()))
        );
    }

    @PostMapping("/{bookingCode}/start")
    ApiResponse<BookingActionResponse> start(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return actionResponse(
                "BOOKING_STARTED",
                "Booking service started",
                lifecycle.start(BookingActionCommand.from(bookingCode, jwt.getSubject()))
        );
    }

    @PostMapping("/{bookingCode}/complete")
    ApiResponse<BookingActionResponse> complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return actionResponse(
                "BOOKING_COMPLETED",
                "Booking completed",
                lifecycle.complete(BookingActionCommand.from(bookingCode, jwt.getSubject()))
        );
    }

    @PostMapping("/{bookingCode}/wait-customer-confirmation")
    ApiResponse<BookingActionResponse> waitForCustomer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return actionResponse(
                "BOOKING_WAITING_CUSTOMER",
                "Booking is waiting for customer confirmation",
                lifecycle.waitForCustomer(
                        BookingActionCommand.from(bookingCode, jwt.getSubject())
                )
        );
    }

    @PostMapping("/{bookingCode}/mark-no-show")
    ApiResponse<BookingActionResponse> markNoShow(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode
    ) {
        return actionResponse(
                "BOOKING_MARKED_NO_SHOW",
                "Booking marked as no-show",
                lifecycle.markNoShow(BookingActionCommand.from(bookingCode, jwt.getSubject()))
        );
    }

    @PostMapping("/{bookingCode}/cancel-member-request")
    ApiResponse<BookingCancellationResponse> cancelMemberRequested(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelBookingRequest request
    ) {
        return cancellationResponse(
                lifecycle.cancelMemberRequested(CancelBookingCommand.from(
                        bookingCode,
                        request.reason(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/{bookingCode}/cancel-by-gym")
    ApiResponse<BookingCancellationResponse> cancelByGym(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelBookingRequest request
    ) {
        return cancellationResponse(
                lifecycle.cancelByGym(CancelBookingCommand.from(
                        bookingCode,
                        request.reason(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/{bookingCode}/interrupt")
    ApiResponse<BookingInterruptionResponse> interrupt(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody InterruptBookingRequest request
    ) {
        return ApiResponse.success(
                "BOOKING_INTERRUPTED",
                "Booking session interrupted; follow-up eligibility recorded",
                BookingInterruptionResponse.fromDomain(
                        interruption.interrupt(InterruptBookingCommand.from(
                                bookingCode,
                                request.reason(),
                                jwt.getSubject()
                        ))
                )
        );
    }

    @PostMapping("/{bookingCode}/reassign-resource")
    ApiResponse<BookingResourceReassignmentResponse> reassignResource(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody ReassignBookingResourceRequest request
    ) {
        return ApiResponse.success(
                "BOOKING_RESOURCE_REASSIGNED",
                "Booking resource reassigned for the remaining service period",
                BookingResourceReassignmentResponse.fromDomain(
                        interruption.reassignResource(ReassignBookingResourceCommand.from(
                                bookingCode,
                                request.reason(),
                                request.resourceType(),
                                request.currentResourceId(),
                                request.replacementResourceId(),
                                jwt.getSubject()
                        ))
                )
        );
    }

    private static ApiResponse<BookingActionResponse> actionResponse(
            String code,
            String message,
            BookingActionDetail detail
    ) {
        return ApiResponse.success(code, message, BookingActionResponse.fromDomain(detail));
    }

    private static ApiResponse<BookingCancellationResponse> cancellationResponse(
            BookingCancellationDetail detail
    ) {
        return ApiResponse.success(
                "BOOKING_CANCELLED",
                "Booking cancelled; restoration eligibility recorded",
                BookingCancellationResponse.fromDomain(detail)
        );
    }
}
