package com.gym.audit.application.service;

import com.gym.audit.application.port.out.ReadAuditLogPort;
import com.gym.audit.application.query.SearchAuditLogsQuery;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditLogQueryServiceTests {
    @Test
    void searchRequiresBranchScopedAuditViewAndReturnsBusinessCodesOnly() {
        ReadAuditLogPort readPort = mock(ReadAuditLogPort.class);
        BranchDirectory branches = mock(BranchDirectory.class);
        BranchAuthorizationService authorization = mock(BranchAuthorizationService.class);
        BranchRef branch = new BranchRef(7L, "BR-HCM-01", "District 1", true);
        when(branches.findRefByCode(branch.code())).thenReturn(Optional.of(branch));
        when(authorization.requireBranchPermission(
                "subject", branch.code(), SecurityPermission.AUDIT_VIEW
        )).thenReturn(new StaffPrincipalRef(1L, 2L, "STF-000001", "Auditor"));
        when(readPort.search(any())).thenReturn(PageResponse.ofPageIndex(
                List.of(new ReadAuditLogPort.AuditLogSource(
                        "STAFF",
                        "STF-000001",
                        "KYC_REQUEST_REVIEWED",
                        "KYC_REQUEST",
                        "KYC-000001",
                        "{\"status\":\"PENDING\"}",
                        "{\"status\":\"APPROVED\"}",
                        "203.0.113.7",
                        OffsetDateTime.parse("2026-08-10T08:00:00Z")
                )),
                1,
                0,
                20
        ));
        AuditLogQueryService service = new AuditLogQueryService(
                readPort,
                branches,
                authorization,
                new ObjectMapper()
        );

        var result = service.search(SearchAuditLogsQuery.from(
                branch.code(),
                null,
                null,
                null,
                null,
                null,
                null,
                "subject",
                1,
                20
        ));

        assertEquals("KYC-000001", result.items().getFirst().entityCode());
        assertEquals("BR-HCM-01", result.items().getFirst().branchCode());
        assertEquals("APPROVED", result.items().getFirst().afterSnapshot().get("status").asString());
        verify(authorization).requireBranchPermission(
                "subject", branch.code(), SecurityPermission.AUDIT_VIEW
        );
    }
}
