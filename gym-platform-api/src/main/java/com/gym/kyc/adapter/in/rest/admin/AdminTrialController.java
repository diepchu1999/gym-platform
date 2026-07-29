package com.gym.kyc.adapter.in.rest.admin;

import com.gym.kyc.adapter.in.rest.admin.request.ActivateTrialRequest;
import com.gym.kyc.adapter.in.rest.admin.response.TrialActivationResponse;
import com.gym.kyc.application.command.ActivateTrialCommand;
import com.gym.kyc.application.port.in.ActivateTrialUseCase;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/members")
class AdminTrialController {
    private final ActivateTrialUseCase activateTrial;

    AdminTrialController(ActivateTrialUseCase activateTrial) {
        this.activateTrial = activateTrial;
    }

    @PostMapping("/{memberCode}/trial")
    ApiResponse<TrialActivationResponse> activate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String memberCode,
            @RequestBody ActivateTrialRequest request
    ) {
        ActivateTrialCommand command = ActivateTrialCommand.from(
                memberCode,
                request.saleBranchCode(),
                jwt.getSubject()
        );
        return ApiResponse.success(
                "TRIAL_ACTIVATED",
                "Trial package activated",
                TrialActivationResponse.fromDomain(activateTrial.handle(command))
        );
    }
}
