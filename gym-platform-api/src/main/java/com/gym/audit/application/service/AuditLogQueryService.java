package com.gym.audit.application.service;

import com.gym.audit.application.port.in.QueryAuditLogUseCase;
import com.gym.audit.application.port.out.ReadAuditLogPort;
import com.gym.audit.application.query.SearchAuditLogsQuery;
import com.gym.audit.application.view.AuditLogListItem;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
class AuditLogQueryService implements QueryAuditLogUseCase {
    private final ReadAuditLogPort readAuditLogPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final ObjectMapper objectMapper;

    AuditLogQueryService(
            ReadAuditLogPort readAuditLogPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            ObjectMapper objectMapper
    ) {
        this.readAuditLogPort = readAuditLogPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogListItem> search(SearchAuditLogsQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + query.branchCode()
                ));
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.AUDIT_VIEW
        );
        return readAuditLogPort.search(new ReadAuditLogPort.SearchCriteria(
                branch.id(),
                query.action(),
                query.entityType(),
                query.entityCode(),
                query.actorCode(),
                query.from(),
                query.to(),
                query.pageIndex(),
                query.size()
        )).map(source -> new AuditLogListItem(
                source.actorType(),
                source.actorCode(),
                source.action(),
                source.entityType(),
                source.entityCode(),
                branch.code(),
                parse(source.beforeData()),
                parse(source.afterData()),
                source.ipAddress(),
                source.createdAt()
        ));
    }

    private JsonNode parse(String json) {
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readTree(json);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Stored audit snapshot is not valid JSON", exception);
        }
    }
}
