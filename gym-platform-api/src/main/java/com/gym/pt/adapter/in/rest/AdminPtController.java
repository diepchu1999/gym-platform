package com.gym.pt.adapter.in.rest;

import com.gym.pt.adapter.in.rest.request.CreateTrainerProfileRequest;
import com.gym.pt.adapter.in.rest.request.ReplaceTrainerAvailabilityRequest;
import com.gym.pt.adapter.in.rest.request.UpdateTrainerProfileRequest;
import com.gym.pt.adapter.in.rest.response.TrainerAvailabilityResponse;
import com.gym.pt.adapter.in.rest.response.TrainerProfileResponse;
import com.gym.pt.application.command.CreateTrainerProfileCommand;
import com.gym.pt.application.command.ReplaceOwnTrainerAvailabilityCommand;
import com.gym.pt.application.command.ReplaceTrainerAvailabilityCommand;
import com.gym.pt.application.command.UpdateTrainerProfileCommand;
import com.gym.pt.application.port.in.GetTrainerAvailabilityUseCase;
import com.gym.pt.application.port.in.GetTrainerProfileUseCase;
import com.gym.pt.application.port.in.ManageTrainerAvailabilityUseCase;
import com.gym.pt.application.port.in.ManageTrainerProfileUseCase;
import com.gym.pt.application.port.in.SearchTrainerProfilesUseCase;
import com.gym.pt.application.query.GetTrainerAvailabilityQuery;
import com.gym.pt.application.query.GetTrainerProfileQuery;
import com.gym.pt.application.query.SearchTrainerProfilesQuery;
import com.gym.pt.application.view.TrainerAvailabilityDetail;
import com.gym.pt.application.view.TrainerProfileDetail;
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
class AdminPtController {
    private final ManageTrainerProfileUseCase manageProfiles;
    private final GetTrainerProfileUseCase getProfiles;
    private final SearchTrainerProfilesUseCase searchProfiles;
    private final ManageTrainerAvailabilityUseCase manageAvailability;
    private final GetTrainerAvailabilityUseCase getAvailability;

    AdminPtController(
            ManageTrainerProfileUseCase manageProfiles,
            GetTrainerProfileUseCase getProfiles,
            SearchTrainerProfilesUseCase searchProfiles,
            ManageTrainerAvailabilityUseCase manageAvailability,
            GetTrainerAvailabilityUseCase getAvailability
    ) {
        this.manageProfiles = manageProfiles;
        this.getProfiles = getProfiles;
        this.searchProfiles = searchProfiles;
        this.manageAvailability = manageAvailability;
        this.getAvailability = getAvailability;
    }

    @PostMapping("/trainers")
    ApiResponse<TrainerProfileResponse> createTrainer(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateTrainerProfileRequest request
    ) {
        return profileResponse(
                "TRAINER_PROFILE_CREATED",
                "Trainer profile created",
                manageProfiles.create(CreateTrainerProfileCommand.from(
                        request.employeeCode(),
                        request.branchCode(),
                        request.trainerTierCode(),
                        request.specialties(),
                        request.pricePerSession(),
                        request.currency(),
                        jwt.getSubject()
                ))
        );
    }

    @PutMapping("/trainers/{trainerCode}")
    ApiResponse<TrainerProfileResponse> updateTrainer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String trainerCode,
            @RequestBody UpdateTrainerProfileRequest request
    ) {
        return profileResponse(
                "TRAINER_PROFILE_UPDATED",
                "Trainer profile updated",
                manageProfiles.update(UpdateTrainerProfileCommand.from(
                        trainerCode,
                        request.trainerTierCode(),
                        request.specialties(),
                        request.pricePerSession(),
                        request.currency(),
                        request.status(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/trainers/{trainerCode}")
    ApiResponse<TrainerProfileResponse> getTrainer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String trainerCode
    ) {
        return profileResponse(
                "TRAINER_PROFILE_FETCHED",
                "Trainer profile fetched",
                getProfiles.get(GetTrainerProfileQuery.from(
                        trainerCode,
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/trainers")
    ApiResponse<PageResponse<TrainerProfileResponse>> searchTrainers(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<TrainerProfileResponse> result = searchProfiles.handle(
                SearchTrainerProfilesQuery.from(
                        branchCode,
                        keyword,
                        status,
                        jwt.getSubject(),
                        page,
                        size
                )
        ).map(TrainerProfileResponse::fromDomain);
        return ApiResponse.success(
                "TRAINER_PROFILES_SEARCHED",
                "Trainer profiles fetched",
                result
        );
    }

    @GetMapping("/trainers/{trainerCode}/availability")
    ApiResponse<TrainerAvailabilityResponse> getTrainerAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String trainerCode
    ) {
        return availabilityResponse(
                "TRAINER_AVAILABILITY_FETCHED",
                "Trainer availability fetched",
                getAvailability.get(GetTrainerAvailabilityQuery.from(
                        trainerCode,
                        jwt.getSubject()
                ))
        );
    }

    @PutMapping("/trainers/{trainerCode}/availability")
    ApiResponse<TrainerAvailabilityResponse> replaceTrainerAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String trainerCode,
            @RequestBody ReplaceTrainerAvailabilityRequest request
    ) {
        return availabilityResponse(
                "TRAINER_AVAILABILITY_REPLACED",
                "Trainer availability replaced",
                manageAvailability.replace(ReplaceTrainerAvailabilityCommand.from(
                        trainerCode,
                        request.toInputs(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/me")
    ApiResponse<TrainerProfileResponse> getOwnProfile(@AuthenticationPrincipal Jwt jwt) {
        return profileResponse(
                "OWN_TRAINER_PROFILE_FETCHED",
                "Own trainer profile fetched",
                getProfiles.getOwn(jwt.getSubject())
        );
    }

    @GetMapping("/me/availability")
    ApiResponse<TrainerAvailabilityResponse> getOwnAvailability(
            @AuthenticationPrincipal Jwt jwt
    ) {
        return availabilityResponse(
                "OWN_TRAINER_AVAILABILITY_FETCHED",
                "Own trainer availability fetched",
                getAvailability.getOwn(jwt.getSubject())
        );
    }

    @PutMapping("/me/availability")
    ApiResponse<TrainerAvailabilityResponse> replaceOwnAvailability(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ReplaceTrainerAvailabilityRequest request
    ) {
        return availabilityResponse(
                "OWN_TRAINER_AVAILABILITY_REPLACED",
                "Own trainer availability replaced",
                manageAvailability.replaceOwn(ReplaceOwnTrainerAvailabilityCommand.from(
                        request.toInputs(),
                        jwt.getSubject()
                ))
        );
    }

    private static ApiResponse<TrainerProfileResponse> profileResponse(
            String code,
            String message,
            TrainerProfileDetail detail
    ) {
        return ApiResponse.success(code, message, TrainerProfileResponse.fromDomain(detail));
    }

    private static ApiResponse<TrainerAvailabilityResponse> availabilityResponse(
            String code,
            String message,
            TrainerAvailabilityDetail detail
    ) {
        return ApiResponse.success(
                code,
                message,
                TrainerAvailabilityResponse.fromDomain(detail)
        );
    }
}
