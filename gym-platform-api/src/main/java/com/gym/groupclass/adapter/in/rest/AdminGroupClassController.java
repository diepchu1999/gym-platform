package com.gym.groupclass.adapter.in.rest;

import com.gym.groupclass.adapter.in.rest.request.CreateClassSessionRequest;
import com.gym.groupclass.adapter.in.rest.request.CreateClassTypeRequest;
import com.gym.groupclass.adapter.in.rest.request.BookClassSessionRequest;
import com.gym.groupclass.adapter.in.rest.request.CancelClassBookingRequest;
import com.gym.groupclass.adapter.in.rest.request.MarkClassAttendanceRequest;
import com.gym.groupclass.adapter.in.rest.request.InterruptClassSessionRequest;
import com.gym.groupclass.adapter.in.rest.response.ClassSessionIncidentResponse;
import com.gym.groupclass.application.command.InterruptClassSessionCommand;
import com.gym.groupclass.application.port.in.InterruptClassSessionUseCase;
import com.gym.groupclass.adapter.in.rest.response.ClassBookingCancellationResponse;
import com.gym.groupclass.adapter.in.rest.response.ClassBookingResponse;
import com.gym.groupclass.adapter.in.rest.response.ClassSessionResponse;
import com.gym.groupclass.adapter.in.rest.response.ClassTypeResponse;
import com.gym.groupclass.application.command.ClassSessionActionCommand;
import com.gym.groupclass.application.command.BookClassSessionCommand;
import com.gym.groupclass.application.command.CancelClassBookingCommand;
import com.gym.groupclass.application.command.CreateClassSessionCommand;
import com.gym.groupclass.application.command.CreateClassTypeCommand;
import com.gym.groupclass.application.command.MarkClassAttendanceCommand;
import com.gym.groupclass.application.port.in.BookClassSessionUseCase;
import com.gym.groupclass.application.port.in.CancelClassBookingUseCase;
import com.gym.groupclass.application.port.in.CreateClassSessionUseCase;
import com.gym.groupclass.application.port.in.CreateClassTypeUseCase;
import com.gym.groupclass.application.port.in.GetClassSessionUseCase;
import com.gym.groupclass.application.port.in.GetClassTypeUseCase;
import com.gym.groupclass.application.port.in.ManageClassSessionLifecycleUseCase;
import com.gym.groupclass.application.port.in.ManageClassAttendanceUseCase;
import com.gym.groupclass.application.port.in.ListClassBookingsUseCase;
import com.gym.groupclass.application.port.in.SearchClassSessionsUseCase;
import com.gym.groupclass.application.port.in.SearchClassTypesUseCase;
import com.gym.groupclass.application.query.GetClassSessionQuery;
import com.gym.groupclass.application.query.GetClassTypeQuery;
import com.gym.groupclass.application.query.ListClassBookingsQuery;
import com.gym.groupclass.application.query.SearchClassSessionsQuery;
import com.gym.groupclass.application.query.SearchClassTypesQuery;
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
@RequestMapping("/api/v1/admin/group-classes")
class AdminGroupClassController {
    private final CreateClassTypeUseCase createType;
    private final GetClassTypeUseCase getType;
    private final SearchClassTypesUseCase searchTypes;
    private final CreateClassSessionUseCase createSession;
    private final GetClassSessionUseCase getSession;
    private final SearchClassSessionsUseCase searchSessions;
    private final ManageClassSessionLifecycleUseCase lifecycle;
    private final BookClassSessionUseCase bookSession;
    private final CancelClassBookingUseCase cancelBooking;
    private final ManageClassAttendanceUseCase attendance;
    private final ListClassBookingsUseCase listBookings;
    private final InterruptClassSessionUseCase interruptSession;

    AdminGroupClassController(
            CreateClassTypeUseCase createType,
            GetClassTypeUseCase getType,
            SearchClassTypesUseCase searchTypes,
            CreateClassSessionUseCase createSession,
            GetClassSessionUseCase getSession,
            SearchClassSessionsUseCase searchSessions,
            ManageClassSessionLifecycleUseCase lifecycle,
            BookClassSessionUseCase bookSession,
            CancelClassBookingUseCase cancelBooking,
            ManageClassAttendanceUseCase attendance,
            ListClassBookingsUseCase listBookings,
            InterruptClassSessionUseCase interruptSession
    ) {
        this.createType = createType;
        this.getType = getType;
        this.searchTypes = searchTypes;
        this.createSession = createSession;
        this.getSession = getSession;
        this.searchSessions = searchSessions;
        this.lifecycle = lifecycle;
        this.bookSession = bookSession;
        this.cancelBooking = cancelBooking;
        this.attendance = attendance;
        this.listBookings = listBookings;
        this.interruptSession = interruptSession;
    }

    @PostMapping("/types")
    ApiResponse<ClassTypeResponse> createType(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateClassTypeRequest request
    ) {
        return ApiResponse.success(
                "CLASS_TYPE_CREATED",
                "Class type created",
                ClassTypeResponse.fromDomain(createType.handle(CreateClassTypeCommand.from(
                        request.branchCode(),
                        request.name(),
                        request.description(),
                        jwt.getSubject()
                )))
        );
    }

    @GetMapping("/types/{typeCode}")
    ApiResponse<ClassTypeResponse> getType(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String typeCode,
            @RequestParam String branchCode
    ) {
        return ApiResponse.success(
                "CLASS_TYPE_FETCHED",
                "Class type fetched",
                ClassTypeResponse.fromDomain(getType.handle(GetClassTypeQuery.from(
                        typeCode,
                        branchCode,
                        jwt.getSubject()
                )))
        );
    }

    @GetMapping("/types")
    ApiResponse<PageResponse<ClassTypeResponse>> searchTypes(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<ClassTypeResponse> result = searchTypes.handle(
                        SearchClassTypesQuery.from(
                                branchCode,
                                keyword,
                                jwt.getSubject(),
                                page,
                                size
                        )
                )
                .map(ClassTypeResponse::fromDomain);
        return ApiResponse.success("CLASS_TYPES_SEARCHED", "Class types fetched", result);
    }

    @PostMapping("/sessions")
    ApiResponse<ClassSessionResponse> createSession(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateClassSessionRequest request
    ) {
        return sessionResponse(
                "CLASS_SESSION_SCHEDULED",
                "Class session scheduled",
                createSession.handle(CreateClassSessionCommand.from(
                        request.classTypeCode(),
                        request.branchCode(),
                        request.roomCode(),
                        request.instructorEmployeeCode(),
                        request.startTime(),
                        request.endTime(),
                        request.capacity(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/sessions/{sessionCode}")
    ApiResponse<ClassSessionResponse> getSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode
    ) {
        return sessionResponse(
                "CLASS_SESSION_FETCHED",
                "Class session fetched",
                getSession.handle(GetClassSessionQuery.from(sessionCode, jwt.getSubject()))
        );
    }

    @GetMapping("/sessions")
    ApiResponse<PageResponse<ClassSessionResponse>> searchSessions(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String classTypeCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String fromTime,
            @RequestParam(required = false) String toTime,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<ClassSessionResponse> result = searchSessions.handle(
                        SearchClassSessionsQuery.from(
                                branchCode,
                                classTypeCode,
                                status,
                                fromTime,
                                toTime,
                                jwt.getSubject(),
                                page,
                                size
                        )
                )
                .map(ClassSessionResponse::fromDomain);
        return ApiResponse.success("CLASS_SESSIONS_SEARCHED", "Class sessions fetched", result);
    }

    @PostMapping("/sessions/{sessionCode}/open")
    ApiResponse<ClassSessionResponse> open(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode
    ) {
        return sessionResponse(
                "CLASS_SESSION_OPENED",
                "Class session opened for booking",
                lifecycle.open(ClassSessionActionCommand.from(sessionCode, jwt.getSubject()))
        );
    }

    @PostMapping("/sessions/{sessionCode}/start")
    ApiResponse<ClassSessionResponse> start(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode
    ) {
        return sessionResponse(
                "CLASS_SESSION_STARTED",
                "Class session started",
                lifecycle.start(ClassSessionActionCommand.from(sessionCode, jwt.getSubject()))
        );
    }

    @PostMapping("/sessions/{sessionCode}/complete")
    ApiResponse<ClassSessionResponse> complete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode
    ) {
        return sessionResponse(
                "CLASS_SESSION_COMPLETED",
                "Class session completed",
                lifecycle.complete(ClassSessionActionCommand.from(sessionCode, jwt.getSubject()))
        );
    }

    @PostMapping("/sessions/{sessionCode}/cancel")
    ApiResponse<ClassSessionResponse> cancel(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode
    ) {
        return sessionResponse(
                "CLASS_SESSION_CANCELLED",
                "Empty class session cancelled",
                lifecycle.cancel(ClassSessionActionCommand.from(sessionCode, jwt.getSubject()))
        );
    }

    @PostMapping("/sessions/{sessionCode}/interrupt")
    ApiResponse<ClassSessionIncidentResponse> interrupt(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode,
            @RequestBody InterruptClassSessionRequest request
    ) {
        return ApiResponse.success(
                "CLASS_SESSION_INTERRUPTED",
                "Class-session interruption recorded",
                ClassSessionIncidentResponse.fromDomain(interruptSession.handle(
                        InterruptClassSessionCommand.from(
                                sessionCode,
                                request.reason(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @PostMapping("/sessions/{sessionCode}/bookings")
    ApiResponse<ClassBookingResponse> book(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode,
            @RequestBody BookClassSessionRequest request
    ) {
        return ApiResponse.success(
                "CLASS_BOOKING_CREATED",
                "Class session booked",
                ClassBookingResponse.fromDomain(bookSession.handle(
                        BookClassSessionCommand.from(
                                sessionCode,
                                request.memberCode(),
                                request.classPassCode(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/sessions/{sessionCode}/bookings")
    ApiResponse<ListResponse<ClassBookingResponse>> listBookings(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String sessionCode
    ) {
        ListResponse<ClassBookingResponse> result = ListResponse.of(
                listBookings.handle(ListClassBookingsQuery.from(
                                sessionCode,
                                jwt.getSubject()
                        ))
                        .stream()
                        .map(ClassBookingResponse::fromDomain)
                        .toList()
        );
        return ApiResponse.success(
                "CLASS_BOOKINGS_FETCHED",
                "Class session bookings fetched",
                result
        );
    }

    @PostMapping("/bookings/{bookingCode}/cancel-member-request")
    ApiResponse<ClassBookingCancellationResponse> cancelMemberRequested(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelClassBookingRequest request
    ) {
        return cancellationResponse(cancelBooking.handle(CancelClassBookingCommand.from(
                bookingCode,
                request.reason(),
                CancelClassBookingCommand.CancellationOrigin.MEMBER,
                jwt.getSubject()
        )));
    }

    @PostMapping("/bookings/{bookingCode}/cancel-by-gym")
    ApiResponse<ClassBookingCancellationResponse> cancelByGym(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody CancelClassBookingRequest request
    ) {
        return cancellationResponse(cancelBooking.handle(CancelClassBookingCommand.from(
                bookingCode,
                request.reason(),
                CancelClassBookingCommand.CancellationOrigin.GYM,
                jwt.getSubject()
        )));
    }

    @PostMapping("/bookings/{bookingCode}/attendance")
    ApiResponse<ClassBookingResponse> markAttendance(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String bookingCode,
            @RequestBody MarkClassAttendanceRequest request
    ) {
        return ApiResponse.success(
                "CLASS_ATTENDANCE_RECORDED",
                "Class attendance recorded",
                ClassBookingResponse.fromDomain(attendance.handle(
                        MarkClassAttendanceCommand.from(
                                bookingCode,
                                request.action(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    private static ApiResponse<ClassBookingCancellationResponse> cancellationResponse(
            com.gym.groupclass.application.view.ClassBookingCancellationDetail detail
    ) {
        return ApiResponse.success(
                "CLASS_BOOKING_CANCELLED",
                "Class booking cancelled",
                ClassBookingCancellationResponse.fromDomain(detail)
        );
    }

    private static ApiResponse<ClassSessionResponse> sessionResponse(
            String code,
            String message,
            com.gym.groupclass.application.view.ClassSessionDetail detail
    ) {
        return ApiResponse.success(code, message, ClassSessionResponse.fromDomain(detail));
    }
}
