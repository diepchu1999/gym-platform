package com.gym.massage.adapter.in.rest;

import com.gym.massage.adapter.in.rest.request.CreateMassageRoomRequest;
import com.gym.massage.adapter.in.rest.request.CreateMassageServiceRequest;
import com.gym.massage.adapter.in.rest.request.ReplaceMassageStaffAvailabilityRequest;
import com.gym.massage.adapter.in.rest.request.UpdateMassageRoomRequest;
import com.gym.massage.adapter.in.rest.request.UpdateMassageServiceRequest;
import com.gym.massage.adapter.in.rest.response.MassageCalendarResponse;
import com.gym.massage.adapter.in.rest.response.MassageRoomResponse;
import com.gym.massage.adapter.in.rest.response.MassageServiceResponse;
import com.gym.massage.adapter.in.rest.response.MassageStaffAvailabilityResponse;
import com.gym.massage.application.command.CreateMassageRoomCommand;
import com.gym.massage.application.command.CreateMassageServiceCommand;
import com.gym.massage.application.command.MassageRoomActionCommand;
import com.gym.massage.application.command.ReplaceMassageStaffAvailabilityCommand;
import com.gym.massage.application.command.UpdateMassageRoomCommand;
import com.gym.massage.application.command.UpdateMassageServiceCommand;
import com.gym.massage.application.port.in.ManageMassageRoomUseCase;
import com.gym.massage.application.port.in.ManageMassageServiceUseCase;
import com.gym.massage.application.port.in.ManageMassageStaffAvailabilityUseCase;
import com.gym.massage.application.port.in.QueryMassageRoomUseCase;
import com.gym.massage.application.port.in.QueryMassageScheduleUseCase;
import com.gym.massage.application.port.in.QueryMassageServiceUseCase;
import com.gym.massage.application.query.GetMassageCalendarQuery;
import com.gym.massage.application.query.GetMassageRoomQuery;
import com.gym.massage.application.query.GetMassageServiceQuery;
import com.gym.massage.application.query.GetMassageStaffAvailabilityQuery;
import com.gym.massage.application.query.SearchMassageRoomsQuery;
import com.gym.massage.application.query.SearchMassageServicesQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.ListResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/massage")
class AdminMassageController {
    private final ManageMassageServiceUseCase manageServices;
    private final QueryMassageServiceUseCase queryServices;
    private final ManageMassageRoomUseCase manageRooms;
    private final QueryMassageRoomUseCase queryRooms;
    private final ManageMassageStaffAvailabilityUseCase manageAvailability;
    private final QueryMassageScheduleUseCase querySchedule;

    AdminMassageController(
            ManageMassageServiceUseCase manageServices,
            QueryMassageServiceUseCase queryServices,
            ManageMassageRoomUseCase manageRooms,
            QueryMassageRoomUseCase queryRooms,
            ManageMassageStaffAvailabilityUseCase manageAvailability,
            QueryMassageScheduleUseCase querySchedule
    ) {
        this.manageServices = manageServices;
        this.queryServices = queryServices;
        this.manageRooms = manageRooms;
        this.queryRooms = queryRooms;
        this.manageAvailability = manageAvailability;
        this.querySchedule = querySchedule;
    }

    @PostMapping("/services")
    ApiResponse<MassageServiceResponse> createService(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateMassageServiceRequest request
    ) {
        return serviceResponse(
                "MASSAGE_SERVICE_CREATED",
                "Massage service created",
                manageServices.create(CreateMassageServiceCommand.from(
                        request.name(),
                        request.durationMinutes(),
                        request.price(),
                        request.currency(),
                        jwt.getSubject()
                ))
        );
    }

    @PutMapping("/services/{serviceCode}")
    ApiResponse<MassageServiceResponse> updateService(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String serviceCode,
            @RequestBody UpdateMassageServiceRequest request
    ) {
        return serviceResponse(
                "MASSAGE_SERVICE_UPDATED",
                "Massage service updated",
                manageServices.update(UpdateMassageServiceCommand.from(
                        serviceCode,
                        request.name(),
                        request.durationMinutes(),
                        request.price(),
                        request.currency(),
                        request.active(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/services/{serviceCode}")
    ApiResponse<MassageServiceResponse> getService(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String serviceCode,
            @RequestParam String branchCode
    ) {
        return serviceResponse(
                "MASSAGE_SERVICE_FETCHED",
                "Massage service fetched",
                queryServices.get(GetMassageServiceQuery.from(
                        serviceCode,
                        branchCode,
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/services")
    ApiResponse<PageResponse<MassageServiceResponse>> searchServices(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "MASSAGE_SERVICES_SEARCHED",
                "Massage services fetched",
                queryServices.search(SearchMassageServicesQuery.from(
                        branchCode,
                        keyword,
                        active,
                        jwt.getSubject(),
                        page,
                        size
                )).map(MassageServiceResponse::fromDomain)
        );
    }

    @PostMapping("/rooms")
    ApiResponse<MassageRoomResponse> createRoom(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateMassageRoomRequest request
    ) {
        return roomResponse(
                "MASSAGE_ROOM_CREATED",
                "Massage room created",
                manageRooms.create(CreateMassageRoomCommand.from(
                        request.branchCode(),
                        request.branchRoomCode(),
                        request.name(),
                        jwt.getSubject()
                ))
        );
    }

    @PutMapping("/rooms/{roomCode}")
    ApiResponse<MassageRoomResponse> updateRoom(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String roomCode,
            @RequestBody UpdateMassageRoomRequest request
    ) {
        return roomResponse(
                "MASSAGE_ROOM_UPDATED",
                "Massage room updated",
                manageRooms.update(UpdateMassageRoomCommand.from(
                        roomCode,
                        request.name(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/rooms/{roomCode}")
    ApiResponse<MassageRoomResponse> getRoom(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String roomCode
    ) {
        return roomResponse(
                "MASSAGE_ROOM_FETCHED",
                "Massage room fetched",
                queryRooms.get(GetMassageRoomQuery.from(roomCode, jwt.getSubject()))
        );
    }

    @GetMapping("/rooms")
    ApiResponse<PageResponse<MassageRoomResponse>> searchRooms(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "MASSAGE_ROOMS_SEARCHED",
                "Massage rooms fetched",
                queryRooms.search(SearchMassageRoomsQuery.from(
                        branchCode,
                        keyword,
                        status,
                        jwt.getSubject(),
                        page,
                        size
                )).map(MassageRoomResponse::fromDomain)
        );
    }

    @GetMapping("/rooms/{roomCode}/calendar")
    ApiResponse<ListResponse<MassageCalendarResponse>> roomCalendar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String roomCode,
            @RequestParam String fromTime,
            @RequestParam String toTime
    ) {
        return calendarResponse(querySchedule.roomCalendar(GetMassageCalendarQuery.from(
                roomCode,
                null,
                fromTime,
                toTime,
                jwt.getSubject()
        )));
    }

    @PutMapping("/staff/{employeeCode}/availability")
    ApiResponse<MassageStaffAvailabilityResponse> replaceAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String employeeCode,
            @RequestParam String branchCode,
            @RequestBody ReplaceMassageStaffAvailabilityRequest request
    ) {
        return availabilityResponse(manageAvailability.replace(
                ReplaceMassageStaffAvailabilityCommand.from(
                        employeeCode,
                        branchCode,
                        request.toInputs(),
                        jwt.getSubject()
                )
        ));
    }

    @GetMapping("/staff/{employeeCode}/availability")
    ApiResponse<MassageStaffAvailabilityResponse> getAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String employeeCode,
            @RequestParam String branchCode
    ) {
        return availabilityResponse(querySchedule.getAvailability(
                GetMassageStaffAvailabilityQuery.from(
                        employeeCode,
                        branchCode,
                        jwt.getSubject()
                )
        ));
    }

    @GetMapping("/staff/{employeeCode}/calendar")
    ApiResponse<ListResponse<MassageCalendarResponse>> staffCalendar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String employeeCode,
            @RequestParam String branchCode,
            @RequestParam String fromTime,
            @RequestParam String toTime
    ) {
        return calendarResponse(querySchedule.staffCalendar(GetMassageCalendarQuery.from(
                employeeCode,
                branchCode,
                fromTime,
                toTime,
                jwt.getSubject()
        )));
    }

    @PostMapping("/rooms/{roomCode}/maintenance")
    ApiResponse<MassageRoomResponse> enterMaintenance(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String roomCode
    ) {
        return roomResponse(
                "MASSAGE_ROOM_MAINTENANCE_STARTED",
                "Massage room entered maintenance",
                manageRooms.enterMaintenance(action(roomCode, jwt))
        );
    }

    @PostMapping("/rooms/{roomCode}/close")
    ApiResponse<MassageRoomResponse> closeRoom(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String roomCode
    ) {
        return roomResponse(
                "MASSAGE_ROOM_CLOSED",
                "Massage room closed",
                manageRooms.close(action(roomCode, jwt))
        );
    }

    @PostMapping("/rooms/{roomCode}/reopen")
    ApiResponse<MassageRoomResponse> reopenRoom(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String roomCode
    ) {
        return roomResponse(
                "MASSAGE_ROOM_REOPENED",
                "Massage room reopened",
                manageRooms.reopen(action(roomCode, jwt))
        );
    }

    @PostMapping("/rooms/{roomCode}/cleaning-complete")
    ApiResponse<MassageRoomResponse> completeCleaning(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String roomCode
    ) {
        return roomResponse(
                "MASSAGE_ROOM_CLEANING_COMPLETED",
                "Massage-room cleaning completed",
                manageRooms.completeCleaning(action(roomCode, jwt))
        );
    }

    private static MassageRoomActionCommand action(String roomCode, Jwt jwt) {
        return MassageRoomActionCommand.from(roomCode, jwt.getSubject());
    }

    private static ApiResponse<MassageServiceResponse> serviceResponse(
            String code,
            String message,
            com.gym.massage.application.view.MassageServiceDetail detail
    ) {
        return ApiResponse.success(code, message, MassageServiceResponse.fromDomain(detail));
    }

    private static ApiResponse<MassageRoomResponse> roomResponse(
            String code,
            String message,
            com.gym.massage.application.view.MassageRoomDetail detail
    ) {
        return ApiResponse.success(code, message, MassageRoomResponse.fromDomain(detail));
    }

    private static ApiResponse<MassageStaffAvailabilityResponse> availabilityResponse(
            com.gym.massage.application.view.MassageStaffAvailabilityDetail detail
    ) {
        return ApiResponse.success(
                "MASSAGE_STAFF_AVAILABILITY_FETCHED",
                "Massage staff availability fetched",
                MassageStaffAvailabilityResponse.fromDomain(detail)
        );
    }

    private static ApiResponse<ListResponse<MassageCalendarResponse>> calendarResponse(
            java.util.List<com.gym.massage.application.view.MassageCalendarItem> items
    ) {
        return ApiResponse.success(
                "MASSAGE_CALENDAR_FETCHED",
                "Massage calendar fetched",
                ListResponse.of(items.stream()
                        .map(MassageCalendarResponse::fromDomain)
                        .toList())
        );
    }
}
