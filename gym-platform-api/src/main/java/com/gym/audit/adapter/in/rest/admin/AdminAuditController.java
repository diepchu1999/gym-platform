package com.gym.audit.adapter.in.rest.admin;

import com.gym.audit.adapter.in.rest.admin.response.AuditLogResponse;
import com.gym.audit.application.port.in.QueryAuditLogUseCase;
import com.gym.audit.application.query.SearchAuditLogsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/v1/admin/audit-logs")
class AdminAuditController {
    private final QueryAuditLogUseCase queryAuditLogs;

    AdminAuditController(QueryAuditLogUseCase queryAuditLogs) {
        this.queryAuditLogs = queryAuditLogs;
    }

    @GetMapping
    ApiResponse<PageResponse<AuditLogResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityCode,
            @RequestParam(required = false) String actorCode,
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "AUDIT_LOGS_SEARCHED",
                "Audit logs fetched",
                queryAuditLogs.search(SearchAuditLogsQuery.from(
                        branchCode,
                        action,
                        entityType,
                        entityCode,
                        actorCode,
                        from,
                        to,
                        jwt.getSubject(),
                        page,
                        size
                )).map(AuditLogResponse::fromDomain)
        );
    }
}
