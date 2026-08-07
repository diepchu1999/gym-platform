package com.gym.pt.adapter.in.rest;

import com.gym.pt.adapter.in.rest.request.CreateTrainerTierRequest;
import com.gym.pt.adapter.in.rest.request.MapPackagePlanTierRequest;
import com.gym.pt.adapter.in.rest.request.UpdateTrainerTierRequest;
import com.gym.pt.adapter.in.rest.response.PackagePlanTierResponse;
import com.gym.pt.adapter.in.rest.response.TrainerTierResponse;
import com.gym.pt.application.command.CreateTrainerTierCommand;
import com.gym.pt.application.command.MapPackagePlanTierCommand;
import com.gym.pt.application.command.UpdateTrainerTierCommand;
import com.gym.pt.application.port.in.GetPackagePlanTierUseCase;
import com.gym.pt.application.port.in.ManageTrainerTierUseCase;
import com.gym.pt.application.port.in.SearchTrainerTiersUseCase;
import com.gym.pt.application.query.GetPackagePlanTierQuery;
import com.gym.pt.application.query.SearchTrainerTiersQuery;
import com.gym.shared.api.ApiResponse;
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
@RequestMapping("/api/v1/admin/pt")
class AdminPtTierController {
    private final ManageTrainerTierUseCase manageTiers;
    private final SearchTrainerTiersUseCase searchTiers;
    private final GetPackagePlanTierUseCase getPackagePlanTier;

    AdminPtTierController(
            ManageTrainerTierUseCase manageTiers,
            SearchTrainerTiersUseCase searchTiers,
            GetPackagePlanTierUseCase getPackagePlanTier
    ) {
        this.manageTiers = manageTiers;
        this.searchTiers = searchTiers;
        this.getPackagePlanTier = getPackagePlanTier;
    }

    @PostMapping("/tiers")
    ApiResponse<TrainerTierResponse> createTier(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateTrainerTierRequest request
    ) {
        return ApiResponse.success(
                "TRAINER_TIER_CREATED",
                "Trainer tier created",
                TrainerTierResponse.fromDomain(manageTiers.create(
                        CreateTrainerTierCommand.from(
                                request.name(),
                                request.description(),
                                request.sortOrder(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @PutMapping("/tiers/{tierCode}")
    ApiResponse<TrainerTierResponse> updateTier(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String tierCode,
            @RequestBody UpdateTrainerTierRequest request
    ) {
        return ApiResponse.success(
                "TRAINER_TIER_UPDATED",
                "Trainer tier updated",
                TrainerTierResponse.fromDomain(manageTiers.update(
                        UpdateTrainerTierCommand.from(
                                tierCode,
                                request.name(),
                                request.description(),
                                request.status(),
                                request.sortOrder(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/tiers")
    ApiResponse<PageResponse<TrainerTierResponse>> searchTiers(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<TrainerTierResponse> result = searchTiers.handle(
                SearchTrainerTiersQuery.from(
                        keyword,
                        status,
                        jwt.getSubject(),
                        page,
                        size
                )
        ).map(TrainerTierResponse::fromDomain);
        return ApiResponse.success("TRAINER_TIERS_SEARCHED", "Trainer tiers fetched", result);
    }

    @PutMapping("/package-plans/{packagePlanCode}/tier")
    ApiResponse<PackagePlanTierResponse> mapPackagePlanTier(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String packagePlanCode,
            @RequestBody MapPackagePlanTierRequest request
    ) {
        return ApiResponse.success(
                "PT_PACKAGE_PLAN_TIER_MAPPED",
                "PT package plan tier mapped",
                PackagePlanTierResponse.fromDomain(manageTiers.mapPackagePlan(
                        MapPackagePlanTierCommand.from(
                                packagePlanCode,
                                request.trainerTierCode(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/package-plans/{packagePlanCode}/tier")
    ApiResponse<PackagePlanTierResponse> getPackagePlanTier(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String packagePlanCode
    ) {
        return ApiResponse.success(
                "PT_PACKAGE_PLAN_TIER_FETCHED",
                "PT package plan tier fetched",
                PackagePlanTierResponse.fromDomain(getPackagePlanTier.handle(
                        GetPackagePlanTierQuery.from(packagePlanCode, jwt.getSubject())
                ))
        );
    }
}
