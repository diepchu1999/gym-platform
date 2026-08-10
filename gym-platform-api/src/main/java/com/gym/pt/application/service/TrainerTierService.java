package com.gym.pt.application.service;

import com.gym.membership.api.PackagePlanDirectory;
import com.gym.membership.api.PackagePlanRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.CreateTrainerTierCommand;
import com.gym.pt.application.command.MapPackagePlanTierCommand;
import com.gym.pt.application.command.UpdateTrainerTierCommand;
import com.gym.pt.application.port.in.GetPackagePlanTierUseCase;
import com.gym.pt.application.port.in.ManageTrainerTierUseCase;
import com.gym.pt.application.port.in.SearchTrainerTiersUseCase;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.query.GetPackagePlanTierQuery;
import com.gym.pt.application.query.SearchTrainerTiersQuery;
import com.gym.pt.application.view.PackagePlanTierDetail;
import com.gym.pt.application.view.TrainerTierDetail;
import com.gym.pt.api.PtPackagePlanTierDirectory;
import com.gym.pt.api.PtPackagePlanTierRef;
import com.gym.pt.domain.TrainerTierStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;

@Service
class TrainerTierService implements ManageTrainerTierUseCase, SearchTrainerTiersUseCase,
        GetPackagePlanTierUseCase, PtPackagePlanTierDirectory {
    private static final String PT_SESSION = "PT_SESSION";
    private static final String UNIQUE_NAME_CONSTRAINT = "ux_trainer_tier_name_ci";

    private final ReadPtPort readPort;
    private final WritePtPort writePort;
    private final PackagePlanDirectory packagePlanDirectory;
    private final BranchAuthorizationService authorizationService;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    TrainerTierService(
            ReadPtPort readPort,
            WritePtPort writePort,
            PackagePlanDirectory packagePlanDirectory,
            BranchAuthorizationService authorizationService,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.packagePlanDirectory = packagePlanDirectory;
        this.authorizationService = authorizationService;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public TrainerTierDetail create(CreateTrainerTierCommand command) {
        authorizationService.requireGlobalPermission(
                command.keycloakUserId(),
                SecurityPermission.PT_TIER_MANAGE
        );
        try {
            WritePtPort.InsertedTrainerTier inserted = writePort.insertTier(
                    new WritePtPort.NewTrainerTier(
                            command.name(),
                            command.description(),
                            command.sortOrder()
                    )
            );
            recordTierEvent(inserted.id(), inserted.code(), "TrainerTierCreated");
            return toDetail(requireTier(inserted.code()));
        } catch (DataIntegrityViolationException exception) {
            throw translateTierConflict(exception);
        }
    }

    @Override
    @Transactional
    public TrainerTierDetail update(UpdateTrainerTierCommand command) {
        authorizationService.requireGlobalPermission(
                command.keycloakUserId(),
                SecurityPermission.PT_TIER_MANAGE
        );
        ReadPtPort.TrainerTierSource tier = requireTier(command.tierCode());
        try {
            int updated = writePort.updateTier(new WritePtPort.TrainerTierUpdate(
                    tier.id(),
                    command.name(),
                    command.description(),
                    command.status(),
                    command.sortOrder()
            ));
            if (updated == 0) {
                throw DomainException.conflict(
                        "Trainer tier was concurrently removed: " + tier.code()
                );
            }
            recordTierEvent(tier.id(), tier.code(), "TrainerTierUpdated");
            return toDetail(requireTier(tier.code()));
        } catch (DataIntegrityViolationException exception) {
            throw translateTierConflict(exception);
        }
    }

    @Override
    @Transactional
    public PackagePlanTierDetail mapPackagePlan(MapPackagePlanTierCommand command) {
        authorizationService.requireGlobalPermission(
                command.keycloakUserId(),
                SecurityPermission.PT_TIER_MANAGE
        );
        PackagePlanRef plan = requirePtSessionPlan(command.packagePlanCode());
        ReadPtPort.TrainerTierSource tier = requireActiveTier(command.trainerTierCode());
        writePort.upsertPackagePlanTier(plan.id(), tier.id());
        ReadPtPort.PackagePlanTierSource mapping = readPort.findPackagePlanTier(plan.id())
                .orElseThrow(() -> DomainException.notFound(
                        "Package plan tier mapping could not be reloaded: " + plan.code()
                ));
        outboxRecorder.record(
                "package_plan_tier",
                plan.id(),
                "PtPackagePlanTierMapped",
                Map.of(
                        "eventVersion", 1,
                        "packagePlanCode", plan.code(),
                        "trainerTierCode", tier.code(),
                        "mappedAt", OffsetDateTime.now(clock).toString()
                )
        );
        return toDetail(plan, mapping);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TrainerTierDetail> handle(SearchTrainerTiersQuery query) {
        authorizationService.requireGlobalPermission(
                query.keycloakUserId(),
                SecurityPermission.PT_TIER_MANAGE
        );
        return readPort.searchTiers(new ReadPtPort.TierSearchCriteria(
                query.keyword(),
                query.status(),
                query.pageIndex(),
                query.size()
        )).map(TrainerTierService::toDetail);
    }

    @Override
    @Transactional(readOnly = true)
    public PackagePlanTierDetail handle(GetPackagePlanTierQuery query) {
        authorizationService.requireGlobalPermission(
                query.keycloakUserId(),
                SecurityPermission.PT_TIER_MANAGE
        );
        PackagePlanRef plan = requirePtSessionPlan(query.packagePlanCode());
        ReadPtPort.PackagePlanTierSource mapping = readPort.findPackagePlanTier(plan.id())
                .orElseThrow(() -> DomainException.notFound(
                        "PT tier mapping not found for package plan: " + plan.code()
                ));
        return toDetail(plan, mapping);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PtPackagePlanTierRef> findByPackagePlanId(long packagePlanId) {
        if (packagePlanId <= 0) {
            return Optional.empty();
        }
        return readPort.findPackagePlanTier(packagePlanId)
                .map(mapping -> new PtPackagePlanTierRef(
                        mapping.packagePlanId(),
                        mapping.trainerTierId(),
                        mapping.trainerTierCode(),
                        mapping.trainerTierName()
                ));
    }

    private PackagePlanRef requirePtSessionPlan(String code) {
        PackagePlanRef plan = packagePlanDirectory.findRefByCode(code)
                .orElseThrow(() -> DomainException.validation(
                        "packagePlanCode not found: " + code
                ));
        if (!PT_SESSION.equals(plan.packageType())) {
            throw DomainException.validation(
                    "Package plan must have packageType=PT_SESSION: " + plan.code()
            );
        }
        return plan;
    }

    private ReadPtPort.TrainerTierSource requireActiveTier(String code) {
        ReadPtPort.TrainerTierSource tier = requireTier(code);
        if (tier.status() != TrainerTierStatus.ACTIVE) {
            throw DomainException.validation("Trainer tier is inactive: " + tier.code());
        }
        return tier;
    }

    private ReadPtPort.TrainerTierSource requireTier(String code) {
        return readPort.findTierByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Trainer tier not found: " + code
                ));
    }

    private void recordTierEvent(long tierId, String tierCode, String eventType) {
        outboxRecorder.record(
                "trainer_tier",
                tierId,
                eventType,
                Map.of(
                        "eventVersion", 1,
                        "trainerTierCode", tierCode,
                        "occurredAt", OffsetDateTime.now(clock).toString()
                )
        );
    }

    private static TrainerTierDetail toDetail(ReadPtPort.TrainerTierSource tier) {
        return new TrainerTierDetail(
                tier.code(),
                tier.name(),
                tier.description(),
                tier.status(),
                tier.sortOrder(),
                tier.createdAt(),
                tier.updatedAt()
        );
    }

    private static PackagePlanTierDetail toDetail(
            PackagePlanRef plan,
            ReadPtPort.PackagePlanTierSource mapping
    ) {
        return new PackagePlanTierDetail(
                plan.code(),
                plan.name(),
                mapping.trainerTierCode(),
                mapping.trainerTierName(),
                mapping.createdAt(),
                mapping.updatedAt()
        );
    }

    private static RuntimeException translateTierConflict(
            DataIntegrityViolationException exception
    ) {
        if (SqlErrors.mentionsConstraint(exception, UNIQUE_NAME_CONSTRAINT)) {
            return DomainException.conflict("Trainer tier name already exists");
        }
        return exception;
    }
}
