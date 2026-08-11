package com.gym.crm.adapter.in.rest.admin;

import com.gym.crm.adapter.in.rest.admin.request.AssignCrmTicketRequest;
import com.gym.crm.adapter.in.rest.admin.request.CompleteCareTaskRequest;
import com.gym.crm.adapter.in.rest.admin.request.ConvertLeadRequest;
import com.gym.crm.adapter.in.rest.admin.request.CreateCareNoteRequest;
import com.gym.crm.adapter.in.rest.admin.request.CreateCareTaskRequest;
import com.gym.crm.adapter.in.rest.admin.request.CreateCrmTicketRequest;
import com.gym.crm.adapter.in.rest.admin.request.CreateLeadRequest;
import com.gym.crm.adapter.in.rest.admin.request.ResolveCrmTicketRequest;
import com.gym.crm.adapter.in.rest.admin.response.CareNoteResponse;
import com.gym.crm.adapter.in.rest.admin.response.CareTaskResponse;
import com.gym.crm.adapter.in.rest.admin.response.CrmTicketResponse;
import com.gym.crm.adapter.in.rest.admin.response.LeadResponse;
import com.gym.crm.application.command.AssignCrmTicketCommand;
import com.gym.crm.application.command.CareTaskActionCommand;
import com.gym.crm.application.command.CompleteCareTaskCommand;
import com.gym.crm.application.command.ConvertLeadCommand;
import com.gym.crm.application.command.CreateCareNoteCommand;
import com.gym.crm.application.command.CreateCareTaskCommand;
import com.gym.crm.application.command.CreateCrmTicketCommand;
import com.gym.crm.application.command.CreateLeadCommand;
import com.gym.crm.application.command.CrmTicketActionCommand;
import com.gym.crm.application.command.LeadActionCommand;
import com.gym.crm.application.command.ResolveCrmTicketCommand;
import com.gym.crm.application.port.in.ManageCareUseCase;
import com.gym.crm.application.port.in.ManageCrmTicketUseCase;
import com.gym.crm.application.port.in.ManageLeadUseCase;
import com.gym.crm.application.port.in.QueryCareUseCase;
import com.gym.crm.application.port.in.QueryCrmTicketUseCase;
import com.gym.crm.application.port.in.QueryLeadUseCase;
import com.gym.crm.application.query.GetCrmResourceQuery;
import com.gym.crm.application.query.SearchCareNotesQuery;
import com.gym.crm.application.query.SearchCareTasksQuery;
import com.gym.crm.application.query.SearchCrmTicketsQuery;
import com.gym.crm.application.query.SearchLeadsQuery;
import com.gym.shared.api.ApiResponse;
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
@RequestMapping("/api/v1/admin/crm")
class AdminCrmController {
    private final ManageLeadUseCase manageLeads;
    private final QueryLeadUseCase queryLeads;
    private final ManageCareUseCase manageCare;
    private final QueryCareUseCase queryCare;
    private final ManageCrmTicketUseCase manageTickets;
    private final QueryCrmTicketUseCase queryTickets;

    AdminCrmController(
            ManageLeadUseCase manageLeads,
            QueryLeadUseCase queryLeads,
            ManageCareUseCase manageCare,
            QueryCareUseCase queryCare,
            ManageCrmTicketUseCase manageTickets,
            QueryCrmTicketUseCase queryTickets
    ) {
        this.manageLeads = manageLeads;
        this.queryLeads = queryLeads;
        this.manageCare = manageCare;
        this.queryCare = queryCare;
        this.manageTickets = manageTickets;
        this.queryTickets = queryTickets;
    }

    @PostMapping("/leads")
    ApiResponse<LeadResponse> createLead(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateLeadRequest request
    ) {
        return lead("CRM_LEAD_CREATED", "CRM lead created", manageLeads.create(
                CreateLeadCommand.from(
                        request.branchCode(), request.fullName(), request.phone(), request.email(),
                        request.source(), request.interestedService(), request.assigneeEmployeeCode(),
                        request.nextFollowUpAt(), jwt.getSubject()
                )
        ));
    }

    @GetMapping("/leads/{leadCode}")
    ApiResponse<LeadResponse> getLead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String leadCode
    ) {
        return lead("CRM_LEAD_FETCHED", "CRM lead fetched", queryLeads.get(
                GetCrmResourceQuery.from(leadCode, jwt.getSubject())
        ));
    }

    @GetMapping("/leads")
    ApiResponse<PageResponse<LeadResponse>> searchLeads(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String assignedEmployeeCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success("CRM_LEADS_SEARCHED", "CRM leads fetched", queryLeads.search(
                SearchLeadsQuery.from(
                        branchCode, keyword, status, assignedEmployeeCode, jwt.getSubject(), page, size
                )
        ).map(LeadResponse::fromDomain));
    }

    @PostMapping("/leads/{leadCode}/contact")
    ApiResponse<LeadResponse> markContacted(@AuthenticationPrincipal Jwt jwt, @PathVariable String leadCode) {
        return lead("CRM_LEAD_CONTACTED", "CRM lead marked contacted", manageLeads.markContacted(
                LeadActionCommand.from(leadCode, jwt.getSubject())
        ));
    }

    @PostMapping("/leads/{leadCode}/mark-interested")
    ApiResponse<LeadResponse> markInterested(@AuthenticationPrincipal Jwt jwt, @PathVariable String leadCode) {
        return lead("CRM_LEAD_INTERESTED", "CRM lead marked interested", manageLeads.markInterested(
                LeadActionCommand.from(leadCode, jwt.getSubject())
        ));
    }

    @PostMapping("/leads/{leadCode}/mark-visited")
    ApiResponse<LeadResponse> markVisited(@AuthenticationPrincipal Jwt jwt, @PathVariable String leadCode) {
        return lead("CRM_LEAD_VISITED", "CRM lead marked visited", manageLeads.markVisited(
                LeadActionCommand.from(leadCode, jwt.getSubject())
        ));
    }

    @PostMapping("/leads/{leadCode}/mark-trial-registered")
    ApiResponse<LeadResponse> markTrialRegistered(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String leadCode
    ) {
        return lead(
                "CRM_LEAD_TRIAL_REGISTERED",
                "CRM lead marked trial registered",
                manageLeads.markTrialRegistered(LeadActionCommand.from(leadCode, jwt.getSubject()))
        );
    }

    @PostMapping("/leads/{leadCode}/convert")
    ApiResponse<LeadResponse> convertLead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String leadCode,
            @RequestBody ConvertLeadRequest request
    ) {
        return lead("CRM_LEAD_CONVERTED", "CRM lead converted", manageLeads.convert(
                ConvertLeadCommand.from(leadCode, request.memberCode(), jwt.getSubject())
        ));
    }

    @PostMapping("/leads/{leadCode}/mark-lost")
    ApiResponse<LeadResponse> markLost(@AuthenticationPrincipal Jwt jwt, @PathVariable String leadCode) {
        return lead("CRM_LEAD_LOST", "CRM lead marked lost", manageLeads.markLost(
                LeadActionCommand.from(leadCode, jwt.getSubject())
        ));
    }

    @PostMapping("/care-tasks")
    ApiResponse<CareTaskResponse> createTask(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateCareTaskRequest request
    ) {
        return task("CRM_CARE_TASK_CREATED", "CRM care task created", manageCare.createTask(
                CreateCareTaskCommand.from(
                        request.branchCode(), request.memberCode(), request.leadCode(), request.taskType(),
                        request.assigneeEmployeeCode(), request.dueAt(), request.note(), jwt.getSubject()
                )
        ));
    }

    @GetMapping("/care-tasks/{taskCode}")
    ApiResponse<CareTaskResponse> getTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String taskCode
    ) {
        return task("CRM_CARE_TASK_FETCHED", "CRM care task fetched", queryCare.getTask(
                GetCrmResourceQuery.from(taskCode, jwt.getSubject())
        ));
    }

    @GetMapping("/care-tasks")
    ApiResponse<PageResponse<CareTaskResponse>> searchTasks(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String memberCode,
            @RequestParam(required = false) String leadCode,
            @RequestParam(required = false) String taskType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String assignedEmployeeCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success("CRM_CARE_TASKS_SEARCHED", "CRM care tasks fetched", queryCare.searchTasks(
                SearchCareTasksQuery.from(
                        branchCode, memberCode, leadCode, taskType, status, assignedEmployeeCode,
                        jwt.getSubject(), page, size
                )
        ).map(CareTaskResponse::fromDomain));
    }

    @PostMapping("/care-tasks/{taskCode}/start")
    ApiResponse<CareTaskResponse> startTask(@AuthenticationPrincipal Jwt jwt, @PathVariable String taskCode) {
        return task("CRM_CARE_TASK_STARTED", "CRM care task started", manageCare.startTask(
                CareTaskActionCommand.from(taskCode, jwt.getSubject())
        ));
    }

    @PostMapping("/care-tasks/{taskCode}/complete")
    ApiResponse<CareTaskResponse> completeTask(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String taskCode,
            @RequestBody CompleteCareTaskRequest request
    ) {
        return task("CRM_CARE_TASK_COMPLETED", "CRM care task completed", manageCare.completeTask(
                CompleteCareTaskCommand.from(taskCode, request.result(), jwt.getSubject())
        ));
    }

    @PostMapping("/care-tasks/{taskCode}/cancel")
    ApiResponse<CareTaskResponse> cancelTask(@AuthenticationPrincipal Jwt jwt, @PathVariable String taskCode) {
        return task("CRM_CARE_TASK_CANCELLED", "CRM care task cancelled", manageCare.cancelTask(
                CareTaskActionCommand.from(taskCode, jwt.getSubject())
        ));
    }

    @PostMapping("/care-notes")
    ApiResponse<CareNoteResponse> addNote(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateCareNoteRequest request
    ) {
        return ApiResponse.success("CRM_CARE_NOTE_CREATED", "CRM care note created", CareNoteResponse.fromDomain(
                manageCare.addNote(CreateCareNoteCommand.from(
                        request.branchCode(), request.memberCode(), request.noteType(), request.note(), jwt.getSubject()
                ))
        ));
    }

    @GetMapping("/care-notes")
    ApiResponse<PageResponse<CareNoteResponse>> searchNotes(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam String memberCode,
            @RequestParam(required = false) String noteType,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success("CRM_CARE_NOTES_SEARCHED", "CRM care notes fetched", queryCare.searchNotes(
                SearchCareNotesQuery.from(
                        branchCode, memberCode, noteType, jwt.getSubject(), page, size
                )
        ).map(CareNoteResponse::fromDomain));
    }

    @PostMapping("/tickets")
    ApiResponse<CrmTicketResponse> createTicket(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateCrmTicketRequest request
    ) {
        return ticket("CRM_TICKET_CREATED", "CRM ticket created", manageTickets.create(
                CreateCrmTicketCommand.from(
                        request.branchCode(), request.memberCode(), request.category(), request.priority(),
                        request.description(), jwt.getSubject()
                )
        ));
    }

    @GetMapping("/tickets/{ticketCode}")
    ApiResponse<CrmTicketResponse> getTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode
    ) {
        return ticket("CRM_TICKET_FETCHED", "CRM ticket fetched", queryTickets.get(
                GetCrmResourceQuery.from(ticketCode, jwt.getSubject())
        ));
    }

    @GetMapping("/tickets")
    ApiResponse<PageResponse<CrmTicketResponse>> searchTickets(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String assignedEmployeeCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success("CRM_TICKETS_SEARCHED", "CRM tickets fetched", queryTickets.search(
                SearchCrmTicketsQuery.from(
                        branchCode, keyword, status, priority, assignedEmployeeCode,
                        jwt.getSubject(), page, size
                )
        ).map(CrmTicketResponse::fromDomain));
    }

    @PostMapping("/tickets/{ticketCode}/assign")
    ApiResponse<CrmTicketResponse> assignTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode,
            @RequestBody AssignCrmTicketRequest request
    ) {
        return ticket("CRM_TICKET_ASSIGNED", "CRM ticket assigned", manageTickets.assign(
                AssignCrmTicketCommand.from(ticketCode, request.assigneeEmployeeCode(), jwt.getSubject())
        ));
    }

    @PostMapping("/tickets/{ticketCode}/start")
    ApiResponse<CrmTicketResponse> startTicket(@AuthenticationPrincipal Jwt jwt, @PathVariable String ticketCode) {
        return ticket("CRM_TICKET_STARTED", "CRM ticket started", manageTickets.start(
                CrmTicketActionCommand.from(ticketCode, jwt.getSubject())
        ));
    }

    @PostMapping("/tickets/{ticketCode}/wait-for-customer")
    ApiResponse<CrmTicketResponse> waitForCustomer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode
    ) {
        return ticket("CRM_TICKET_WAITING", "CRM ticket waiting for customer", manageTickets.waitForCustomer(
                CrmTicketActionCommand.from(ticketCode, jwt.getSubject())
        ));
    }

    @PostMapping("/tickets/{ticketCode}/resume")
    ApiResponse<CrmTicketResponse> resumeTicket(@AuthenticationPrincipal Jwt jwt, @PathVariable String ticketCode) {
        return ticket("CRM_TICKET_RESUMED", "CRM ticket resumed", manageTickets.resume(
                CrmTicketActionCommand.from(ticketCode, jwt.getSubject())
        ));
    }

    @PostMapping("/tickets/{ticketCode}/resolve")
    ApiResponse<CrmTicketResponse> resolveTicket(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String ticketCode,
            @RequestBody ResolveCrmTicketRequest request
    ) {
        return ticket("CRM_TICKET_RESOLVED", "CRM ticket resolved", manageTickets.resolve(
                ResolveCrmTicketCommand.from(ticketCode, request.resolution(), jwt.getSubject())
        ));
    }

    @PostMapping("/tickets/{ticketCode}/close")
    ApiResponse<CrmTicketResponse> closeTicket(@AuthenticationPrincipal Jwt jwt, @PathVariable String ticketCode) {
        return ticket("CRM_TICKET_CLOSED", "CRM ticket closed", manageTickets.close(
                CrmTicketActionCommand.from(ticketCode, jwt.getSubject())
        ));
    }

    private static ApiResponse<LeadResponse> lead(String code, String message, com.gym.crm.application.view.LeadDetail detail) {
        return ApiResponse.success(code, message, LeadResponse.fromDomain(detail));
    }

    private static ApiResponse<CareTaskResponse> task(String code, String message, com.gym.crm.application.view.CareTaskDetail detail) {
        return ApiResponse.success(code, message, CareTaskResponse.fromDomain(detail));
    }

    private static ApiResponse<CrmTicketResponse> ticket(String code, String message, com.gym.crm.application.view.CrmTicketDetail detail) {
        return ApiResponse.success(code, message, CrmTicketResponse.fromDomain(detail));
    }
}
