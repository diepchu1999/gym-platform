package com.gym.privateroom.adapter.in.rest;

import com.gym.privateroom.adapter.in.rest.request.CreatePrivateRoomRequest;
import com.gym.privateroom.adapter.in.rest.request.UpdatePrivateRoomRequest;
import com.gym.privateroom.adapter.in.rest.response.PrivateRoomCalendarResponse;
import com.gym.privateroom.adapter.in.rest.response.PrivateRoomResponse;
import com.gym.privateroom.application.command.CreatePrivateRoomCommand;
import com.gym.privateroom.application.command.PrivateRoomActionCommand;
import com.gym.privateroom.application.command.UpdatePrivateRoomCommand;
import com.gym.privateroom.application.port.in.GetPrivateRoomCalendarUseCase;
import com.gym.privateroom.application.port.in.GetPrivateRoomUseCase;
import com.gym.privateroom.application.port.in.ManagePrivateRoomUseCase;
import com.gym.privateroom.application.port.in.SearchPrivateRoomsUseCase;
import com.gym.privateroom.application.query.GetPrivateRoomCalendarQuery;
import com.gym.privateroom.application.query.GetPrivateRoomQuery;
import com.gym.privateroom.application.query.SearchPrivateRoomsQuery;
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
@RequestMapping("/api/v1/admin/private-rooms")
class AdminPrivateRoomController {
    private final ManagePrivateRoomUseCase manageRooms;
    private final GetPrivateRoomUseCase getRoom;
    private final SearchPrivateRoomsUseCase searchRooms;
    private final GetPrivateRoomCalendarUseCase getCalendar;

    AdminPrivateRoomController(
            ManagePrivateRoomUseCase manageRooms,
            GetPrivateRoomUseCase getRoom,
            SearchPrivateRoomsUseCase searchRooms,
            GetPrivateRoomCalendarUseCase getCalendar
    ) {
        this.manageRooms = manageRooms;
        this.getRoom = getRoom;
        this.searchRooms = searchRooms;
        this.getCalendar = getCalendar;
    }

    @PostMapping
    ApiResponse<PrivateRoomResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreatePrivateRoomRequest request
    ) {
        return response(
                "PRIVATE_ROOM_CREATED",
                "Private room created",
                manageRooms.create(CreatePrivateRoomCommand.from(
                        request.branchCode(),
                        request.branchRoomCode(),
                        request.name(),
                        request.capacity(),
                        request.hourlyPrice(),
                        request.currency(),
                        jwt.getSubject()
                ))
        );
    }

    @PutMapping("/{privateRoomCode}")
    ApiResponse<PrivateRoomResponse> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String privateRoomCode,
            @RequestBody UpdatePrivateRoomRequest request
    ) {
        return response(
                "PRIVATE_ROOM_UPDATED",
                "Private room updated",
                manageRooms.update(UpdatePrivateRoomCommand.from(
                        privateRoomCode,
                        request.name(),
                        request.capacity(),
                        request.hourlyPrice(),
                        request.currency(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/{privateRoomCode}")
    ApiResponse<PrivateRoomResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String privateRoomCode
    ) {
        return response(
                "PRIVATE_ROOM_FETCHED",
                "Private room fetched",
                getRoom.handle(GetPrivateRoomQuery.from(
                        privateRoomCode,
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping
    ApiResponse<PageResponse<PrivateRoomResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<PrivateRoomResponse> result = searchRooms.handle(
                        SearchPrivateRoomsQuery.from(
                                branchCode,
                                keyword,
                                status,
                                jwt.getSubject(),
                                page,
                                size
                        )
                )
                .map(PrivateRoomResponse::fromDomain);
        return ApiResponse.success(
                "PRIVATE_ROOMS_SEARCHED",
                "Private rooms fetched",
                result
        );
    }

    @GetMapping("/{privateRoomCode}/calendar")
    ApiResponse<ListResponse<PrivateRoomCalendarResponse>> calendar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String privateRoomCode,
            @RequestParam String fromTime,
            @RequestParam String toTime
    ) {
        ListResponse<PrivateRoomCalendarResponse> result = ListResponse.of(
                getCalendar.handle(GetPrivateRoomCalendarQuery.from(
                                privateRoomCode,
                                fromTime,
                                toTime,
                                jwt.getSubject()
                        ))
                        .stream()
                        .map(PrivateRoomCalendarResponse::fromDomain)
                        .toList()
        );
        return ApiResponse.success(
                "PRIVATE_ROOM_CALENDAR_FETCHED",
                "Private-room calendar fetched",
                result
        );
    }

    @PostMapping("/{privateRoomCode}/maintenance")
    ApiResponse<PrivateRoomResponse> enterMaintenance(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String privateRoomCode
    ) {
        return response(
                "PRIVATE_ROOM_MAINTENANCE_STARTED",
                "Private room entered maintenance",
                manageRooms.enterMaintenance(action(privateRoomCode, jwt))
        );
    }

    @PostMapping("/{privateRoomCode}/close")
    ApiResponse<PrivateRoomResponse> close(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String privateRoomCode
    ) {
        return response(
                "PRIVATE_ROOM_CLOSED",
                "Private room closed",
                manageRooms.close(action(privateRoomCode, jwt))
        );
    }

    @PostMapping("/{privateRoomCode}/reopen")
    ApiResponse<PrivateRoomResponse> reopen(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String privateRoomCode
    ) {
        return response(
                "PRIVATE_ROOM_REOPENED",
                "Private room reopened",
                manageRooms.reopen(action(privateRoomCode, jwt))
        );
    }

    @PostMapping("/{privateRoomCode}/cleaning-complete")
    ApiResponse<PrivateRoomResponse> completeCleaning(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String privateRoomCode
    ) {
        return response(
                "PRIVATE_ROOM_CLEANING_COMPLETED",
                "Private-room cleaning completed",
                manageRooms.completeCleaning(action(privateRoomCode, jwt))
        );
    }

    private static PrivateRoomActionCommand action(String privateRoomCode, Jwt jwt) {
        return PrivateRoomActionCommand.from(privateRoomCode, jwt.getSubject());
    }

    private static ApiResponse<PrivateRoomResponse> response(
            String code,
            String message,
            com.gym.privateroom.application.view.PrivateRoomDetail detail
    ) {
        return ApiResponse.success(code, message, PrivateRoomResponse.fromDomain(detail));
    }
}
