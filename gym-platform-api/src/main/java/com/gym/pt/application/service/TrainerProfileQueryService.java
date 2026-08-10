package com.gym.pt.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.pt.application.port.in.GetTrainerProfileUseCase;
import com.gym.pt.application.port.in.SearchTrainerProfilesUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.query.GetTrainerProfileQuery;
import com.gym.pt.application.query.SearchTrainerProfilesQuery;
import com.gym.pt.application.view.TrainerProfileDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TrainerProfileQueryService implements GetTrainerProfileUseCase,
        SearchTrainerProfilesUseCase {
    private final ReadPtPort readPort;
    private final BranchDirectory branchDirectory;
    private final BranchAuthorizationService authorizationService;
    private final TrainerProfileAssembler assembler;

    TrainerProfileQueryService(
            ReadPtPort readPort,
            BranchDirectory branchDirectory,
            BranchAuthorizationService authorizationService,
            TrainerProfileAssembler assembler
    ) {
        this.readPort = readPort;
        this.branchDirectory = branchDirectory;
        this.authorizationService = authorizationService;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerProfileDetail get(GetTrainerProfileQuery query) {
        ReadPtPort.TrainerProfileSource trainer = requireTrainer(query.trainerCode());
        BranchRef branch = requireBranch(trainer);
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.PT_VIEW
        );
        return assembler.toDetail(trainer);
    }

    @Override
    @Transactional(readOnly = true)
    public TrainerProfileDetail getOwn(String keycloakUserId) {
        StaffPrincipalRef staff = authorizationService.resolveStaffPrincipal(keycloakUserId);
        ReadPtPort.TrainerProfileSource trainer = readPort.findTrainerByStaffId(staff.id())
                .orElseThrow(() -> DomainException.notFound(
                        "Trainer profile not found for current staff"
                ));
        requireOwnAccess(trainer, keycloakUserId, staff);
        return assembler.toDetail(trainer);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TrainerProfileDetail> handle(SearchTrainerProfilesQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + query.branchCode()
                ));
        authorizationService.requireBranchPermission(
                query.keycloakUserId(),
                branch.code(),
                SecurityPermission.PT_VIEW
        );
        PageResponse<ReadPtPort.TrainerProfileSource> page = readPort.searchTrainers(
                new ReadPtPort.TrainerSearchCriteria(
                        branch.id(),
                        query.keyword(),
                        query.status(),
                        query.pageIndex(),
                        query.size()
                )
        );
        return PageResponse.of(
                assembler.toDetails(page.items()),
                page.total(),
                page.page(),
                page.size(),
                page.totalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
    }

    private ReadPtPort.TrainerProfileSource requireTrainer(String code) {
        return readPort.findTrainerByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Trainer profile not found: " + code
                ));
    }

    private BranchRef requireBranch(ReadPtPort.TrainerProfileSource trainer) {
        return branchDirectory.findRefById(trainer.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Trainer branch no longer exists: " + trainer.code()
                ));
    }

    private void requireOwnAccess(
            ReadPtPort.TrainerProfileSource trainer,
            String keycloakUserId,
            StaffPrincipalRef staff
    ) {
        BranchRef branch = requireBranch(trainer);
        StaffPrincipalRef authorized = authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.PT_MANAGE_OWN
        );
        if (authorized.id() != trainer.staffId() || staff.id() != trainer.staffId()) {
            throw DomainException.forbidden(
                    "Personal trainers may view only their own profile"
            );
        }
    }
}
