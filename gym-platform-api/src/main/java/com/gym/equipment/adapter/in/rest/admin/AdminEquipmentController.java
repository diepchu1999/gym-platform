package com.gym.equipment.adapter.in.rest.admin;

import com.gym.equipment.adapter.in.rest.admin.request.AssignMaintenanceTicketRequest;
import com.gym.equipment.adapter.in.rest.admin.request.ChangeEquipmentStatusRequest;
import com.gym.equipment.adapter.in.rest.admin.request.CreateEquipmentAssetRequest;
import com.gym.equipment.adapter.in.rest.admin.request.MaintenanceTicketActionRequest;
import com.gym.equipment.adapter.in.rest.admin.request.ReportEquipmentIssueRequest;
import com.gym.equipment.adapter.in.rest.admin.request.ReportMemberEquipmentIssueRequest;
import com.gym.equipment.adapter.in.rest.admin.request.ResolveMaintenanceTicketRequest;
import com.gym.equipment.adapter.in.rest.admin.request.UpdateEquipmentAssetRequest;
import com.gym.equipment.adapter.in.rest.admin.response.EquipmentAssetResponse;
import com.gym.equipment.adapter.in.rest.admin.response.MaintenanceHistoryResponse;
import com.gym.equipment.adapter.in.rest.admin.response.MaintenanceTicketResponse;
import com.gym.equipment.application.command.AssignMaintenanceTicketCommand;
import com.gym.equipment.application.command.ChangeEquipmentStatusCommand;
import com.gym.equipment.application.command.CreateEquipmentAssetCommand;
import com.gym.equipment.application.command.MaintenanceTicketActionCommand;
import com.gym.equipment.application.command.ReportEquipmentIssueCommand;
import com.gym.equipment.application.command.ResolveMaintenanceTicketCommand;
import com.gym.equipment.application.command.UpdateEquipmentAssetCommand;
import com.gym.equipment.application.port.in.ManageEquipmentAssetUseCase;
import com.gym.equipment.application.port.in.ManageMaintenanceTicketUseCase;
import com.gym.equipment.application.port.in.QueryEquipmentAssetUseCase;
import com.gym.equipment.application.port.in.QueryMaintenanceHistoryUseCase;
import com.gym.equipment.application.port.in.QueryMaintenanceTicketUseCase;
import com.gym.equipment.application.port.in.ReportEquipmentIssueUseCase;
import com.gym.equipment.application.query.GetEquipmentResourceQuery;
import com.gym.equipment.application.query.SearchEquipmentAssetsQuery;
import com.gym.equipment.application.query.SearchMaintenanceHistoryQuery;
import com.gym.equipment.application.query.SearchMaintenanceTicketsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/equipment")
class AdminEquipmentController {
    private final ManageEquipmentAssetUseCase manageAssets;
    private final QueryEquipmentAssetUseCase queryAssets;
    private final ReportEquipmentIssueUseCase reportIssues;
    private final ManageMaintenanceTicketUseCase manageTickets;
    private final QueryMaintenanceTicketUseCase queryTickets;
    private final QueryMaintenanceHistoryUseCase queryHistory;

    AdminEquipmentController(
            ManageEquipmentAssetUseCase manageAssets,
            QueryEquipmentAssetUseCase queryAssets,
            ReportEquipmentIssueUseCase reportIssues,
            ManageMaintenanceTicketUseCase manageTickets,
            QueryMaintenanceTicketUseCase queryTickets,
            QueryMaintenanceHistoryUseCase queryHistory
    ) {
        this.manageAssets = manageAssets;
        this.queryAssets = queryAssets;
        this.reportIssues = reportIssues;
        this.manageTickets = manageTickets;
        this.queryTickets = queryTickets;
        this.queryHistory = queryHistory;
    }

    @PostMapping("/assets")
    ApiResponse<EquipmentAssetResponse> createAsset(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateEquipmentAssetRequest request
    ) {
        return assetResponse(
                "EQUIPMENT_ASSET_CREATED",
                "Equipment asset created",
                manageAssets.create(CreateEquipmentAssetCommand.from(
                        request.branchCode(),
                        request.name(),
                        request.category(),
                        request.roomCode(),
                        request.area(),
                        request.purchaseDate(),
                        request.supplier(),
                        request.nextMaintenanceDate(),
                        request.qrCode(),
                        jwt.getSubject()
                ))
        );
    }

    @PutMapping("/assets/{assetCode}")
    ApiResponse<EquipmentAssetResponse> updateAsset(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String assetCode,
            @RequestBody UpdateEquipmentAssetRequest request
    ) {
        return assetResponse(
                "EQUIPMENT_ASSET_UPDATED",
                "Equipment asset updated",
                manageAssets.update(UpdateEquipmentAssetCommand.from(
                        assetCode,
                        request.name(),
                        request.category(),
                        request.roomCode(),
                        request.area(),
                        request.purchaseDate(),
                        request.supplier(),
                        request.nextMaintenanceDate(),
                        request.qrCode(),
                        jwt.getSubject()
                ))
        );
    }

    @PatchMapping("/assets/{assetCode}/status")
    ApiResponse<EquipmentAssetResponse> changeAssetStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String assetCode,
            @RequestBody ChangeEquipmentStatusRequest request
    ) {
        return assetResponse(
                "EQUIPMENT_STATUS_CHANGED",
                "Equipment status changed",
                manageAssets.changeStatus(ChangeEquipmentStatusCommand.from(
                        assetCode,
                        request.status(),
                        request.note(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/assets/{assetCode}")
    ApiResponse<EquipmentAssetResponse> getAsset(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String assetCode
    ) {
        return assetResponse(
                "EQUIPMENT_ASSET_FETCHED",
                "Equipment asset fetched",
                queryAssets.get(GetEquipmentResourceQuery.from(
                        assetCode,
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/assets")
    ApiResponse<PageResponse<EquipmentAssetResponse>> searchAssets(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String roomCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "EQUIPMENT_ASSETS_SEARCHED",
                "Equipment assets fetched",
                queryAssets.search(SearchEquipmentAssetsQuery.from(
                        branchCode,
                        keyword,
                        category,
                        status,
                        roomCode,
                        jwt.getSubject(),
                        page,
                        size
                )).map(EquipmentAssetResponse::fromDomain)
        );
    }

    @PostMapping("/assets/{assetCode}/issues/staff")
    ApiResponse<MaintenanceTicketResponse> reportStaffIssue(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String assetCode,
            @RequestBody ReportEquipmentIssueRequest request
    ) {
        return ticketResponse(
                "MAINTENANCE_ISSUE_REPORTED",
                "Equipment issue reported by staff",
                reportIssues.report(ReportEquipmentIssueCommand.byStaff(
                        assetCode,
                        request.issueDescription(),
                        request.priority(),
                        request.imageKey(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/assets/{assetCode}/issues/member")
    ApiResponse<MaintenanceTicketResponse> reportMemberIssue(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String assetCode,
            @RequestBody ReportMemberEquipmentIssueRequest request
    ) {
        return ticketResponse(
                "MAINTENANCE_ISSUE_REPORTED",
                "Equipment issue reported for member",
                reportIssues.report(ReportEquipmentIssueCommand.byMember(
                        assetCode,
                        request.memberCode(),
                        request.issueDescription(),
                        request.priority(),
                        request.imageKey(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/maintenance-tickets/{ticketCode}")
    ApiResponse<MaintenanceTicketResponse> getTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode
    ) {
        return ticketResponse(
                "MAINTENANCE_TICKET_FETCHED",
                "Maintenance ticket fetched",
                queryTickets.get(GetEquipmentResourceQuery.from(
                        ticketCode,
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/maintenance-tickets")
    ApiResponse<PageResponse<MaintenanceTicketResponse>> searchTickets(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String assetCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "MAINTENANCE_TICKETS_SEARCHED",
                "Maintenance tickets fetched",
                queryTickets.search(SearchMaintenanceTicketsQuery.from(
                        branchCode,
                        keyword,
                        assetCode,
                        status,
                        priority,
                        jwt.getSubject(),
                        page,
                        size
                )).map(MaintenanceTicketResponse::fromDomain)
        );
    }

    @PostMapping("/maintenance-tickets/{ticketCode}/assign")
    ApiResponse<MaintenanceTicketResponse> assignTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode,
            @RequestBody AssignMaintenanceTicketRequest request
    ) {
        return ticketResponse(
                "MAINTENANCE_TICKET_ASSIGNED",
                "Maintenance ticket assigned",
                manageTickets.assign(AssignMaintenanceTicketCommand.from(
                        ticketCode,
                        request.assigneeEmployeeCode(),
                        request.note(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/maintenance-tickets/{ticketCode}/start")
    ApiResponse<MaintenanceTicketResponse> startTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode,
            @RequestBody(required = false) MaintenanceTicketActionRequest request
    ) {
        return ticketResponse(
                "MAINTENANCE_STARTED",
                "Maintenance started",
                manageTickets.start(action(ticketCode, request, jwt))
        );
    }

    @PostMapping("/maintenance-tickets/{ticketCode}/wait-for-customer")
    ApiResponse<MaintenanceTicketResponse> waitForCustomer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode,
            @RequestBody(required = false) MaintenanceTicketActionRequest request
    ) {
        return ticketResponse(
                "MAINTENANCE_WAITING_FOR_CUSTOMER",
                "Maintenance ticket is waiting for customer",
                manageTickets.waitForCustomer(action(ticketCode, request, jwt))
        );
    }

    @PostMapping("/maintenance-tickets/{ticketCode}/resolve")
    ApiResponse<MaintenanceTicketResponse> resolveTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode,
            @RequestBody ResolveMaintenanceTicketRequest request
    ) {
        return ticketResponse(
                "MAINTENANCE_RESOLVED",
                "Maintenance resolved",
                manageTickets.resolve(ResolveMaintenanceTicketCommand.from(
                        ticketCode,
                        request.resolution(),
                        request.cost(),
                        request.resolvedEquipmentStatus(),
                        request.note(),
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/maintenance-tickets/{ticketCode}/close")
    ApiResponse<MaintenanceTicketResponse> closeTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode,
            @RequestBody(required = false) MaintenanceTicketActionRequest request
    ) {
        return ticketResponse(
                "MAINTENANCE_TICKET_CLOSED",
                "Maintenance ticket closed",
                manageTickets.close(action(ticketCode, request, jwt))
        );
    }

    @GetMapping("/maintenance-history")
    ApiResponse<PageResponse<MaintenanceHistoryResponse>> searchHistory(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String assetCode,
            @RequestParam(required = false) String ticketCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "MAINTENANCE_HISTORY_SEARCHED",
                "Maintenance history fetched",
                queryHistory.search(SearchMaintenanceHistoryQuery.from(
                        branchCode,
                        assetCode,
                        ticketCode,
                        jwt.getSubject(),
                        page,
                        size
                )).map(MaintenanceHistoryResponse::fromDomain)
        );
    }

    private static MaintenanceTicketActionCommand action(
            String ticketCode,
            MaintenanceTicketActionRequest request,
            Jwt jwt
    ) {
        return MaintenanceTicketActionCommand.from(
                ticketCode,
                request == null ? null : request.note(),
                jwt.getSubject()
        );
    }

    private static ApiResponse<EquipmentAssetResponse> assetResponse(
            String code,
            String message,
            com.gym.equipment.application.view.EquipmentAssetDetail detail
    ) {
        return ApiResponse.success(code, message, EquipmentAssetResponse.fromDomain(detail));
    }

    private static ApiResponse<MaintenanceTicketResponse> ticketResponse(
            String code,
            String message,
            com.gym.equipment.application.view.MaintenanceTicketDetail detail
    ) {
        return ApiResponse.success(code, message, MaintenanceTicketResponse.fromDomain(detail));
    }
}
