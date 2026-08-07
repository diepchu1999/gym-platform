package com.gym.groupclass.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.groupclass.application.port.in.GetClassSessionUseCase;
import com.gym.groupclass.application.port.in.GetClassTypeUseCase;
import com.gym.groupclass.application.port.in.SearchClassSessionsUseCase;
import com.gym.groupclass.application.port.in.SearchClassTypesUseCase;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.query.GetClassSessionQuery;
import com.gym.groupclass.application.query.GetClassTypeQuery;
import com.gym.groupclass.application.query.SearchClassSessionsQuery;
import com.gym.groupclass.application.query.SearchClassTypesQuery;
import com.gym.groupclass.application.view.ClassSessionDetail;
import com.gym.groupclass.application.view.ClassTypeDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class GroupClassQueryService implements GetClassTypeUseCase, SearchClassTypesUseCase,
        GetClassSessionUseCase, SearchClassSessionsUseCase {
    private final ReadGroupClassPort readPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final ClassSessionDetailAssembler assembler;

    GroupClassQueryService(
            ReadGroupClassPort readPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            ClassSessionDetailAssembler assembler
    ) {
        this.readPort = readPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public ClassTypeDetail handle(GetClassTypeQuery query) {
        requireViewPermission(query.branchCode(), query.keycloakUserId());
        return readPort.findTypeByCode(query.typeCode())
                .map(ClassTypeCommandService::toDetail)
                .orElseThrow(() -> DomainException.notFound(
                        "Class type not found: " + query.typeCode()
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClassTypeDetail> handle(SearchClassTypesQuery query) {
        requireViewPermission(query.branchCode(), query.keycloakUserId());
        return readPort.searchTypes(new ReadGroupClassPort.TypeSearchCriteria(
                        query.keyword(),
                        query.pageIndex(),
                        query.size()
                ))
                .map(ClassTypeCommandService::toDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public ClassSessionDetail handle(GetClassSessionQuery query) {
        ReadGroupClassPort.ClassSessionSource session = readPort.findSessionByCode(
                        query.sessionCode()
                )
                .orElseThrow(() -> DomainException.notFound(
                        "Class session not found: " + query.sessionCode()
                ));
        BranchRef branch = requireBranchById(session.branchId(), session.code());
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.CLASS_VIEW
        );
        return assembler.toDetail(session);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ClassSessionDetail> handle(SearchClassSessionsQuery query) {
        BranchRef branch = requireViewPermission(query.branchCode(), query.keycloakUserId());
        PageResponse<ReadGroupClassPort.ClassSessionSource> sources = readPort.searchSessions(
                new ReadGroupClassPort.SessionSearchCriteria(
                        branch.id(),
                        query.classTypeCode(),
                        query.status(),
                        query.fromTime(),
                        query.toTime(),
                        query.pageIndex(),
                        query.size()
                )
        );
        return PageResponse.of(
                assembler.toDetails(sources.items()),
                sources.total(),
                sources.page(),
                sources.size(),
                sources.totalPages(),
                sources.hasNext(),
                sources.hasPrevious()
        );
    }

    private BranchRef requireViewPermission(String branchCode, String keycloakUserId) {
        BranchRef branch = branchDirectory.findRefByCode(branchCode)
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + branchCode
                ));
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.CLASS_VIEW
        );
        return branch;
    }

    private BranchRef requireBranchById(long branchId, String sessionCode) {
        return branchDirectory.findRefById(branchId)
                .orElseThrow(() -> DomainException.conflict(
                        "Class session branch no longer exists: " + sessionCode
                ));
    }
}
