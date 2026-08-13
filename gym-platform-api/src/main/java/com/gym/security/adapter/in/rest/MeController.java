package com.gym.security.adapter.in.rest;

import com.gym.shared.api.ApiResponse;
import com.gym.security.application.port.in.GetCurrentStaffAccessUseCase;
import com.gym.security.application.view.StaffAccessProfile;
import com.gym.security.application.view.StaffBranchAccess;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@RestController
class MeController {
    private final GetCurrentStaffAccessUseCase getCurrentStaffAccessUseCase;

    MeController(GetCurrentStaffAccessUseCase getCurrentStaffAccessUseCase) {
        this.getCurrentStaffAccessUseCase = getCurrentStaffAccessUseCase;
    }

    @GetMapping("/api/v1/admin/me")
    ApiResponse<MeResponse> me(@AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        StaffAccessProfile accessProfile = getCurrentStaffAccessUseCase.handle(jwt.getSubject());
        return ApiResponse.success(
                "CURRENT_USER_FETCHED",
                "Current user fetched",
                MeResponse.from(jwt, authentication, accessProfile)
        );
    }

    private record MeResponse(
            String sub,
            String preferredUsername,
            List<String> realmRoles,
            List<String> authorities,
            StaffResponse staff,
            String accessScope,
            List<String> globalPermissions,
            List<BranchAccessResponse> branches
    ) {
        static MeResponse from(
                Jwt jwt,
                Authentication authentication,
                StaffAccessProfile profile
        ) {
            return new MeResponse(
                    jwt.getSubject(),
                    jwt.getClaimAsString("preferred_username"),
                    realmRoles(jwt),
                    authorities(authentication),
                    new StaffResponse(profile.employeeCode(), profile.fullName()),
                    profile.accessScope().name(),
                    profile.globalPermissions(),
                    profile.branches().stream().map(BranchAccessResponse::from).toList()
            );
        }

        private static List<String> realmRoles(Jwt jwt) {
            Object realmAccessClaim = jwt.getClaim("realm_access");
            if (!(realmAccessClaim instanceof Map<?, ?> realmAccess)) {
                return List.of();
            }

            Object rolesClaim = realmAccess.get("roles");
            if (!(rolesClaim instanceof Collection<?> roles)) {
                return List.of();
            }

            return roles.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .sorted()
                    .toList();
        }

        private static List<String> authorities(Authentication authentication) {
            return authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .sorted()
                    .toList();
        }
    }

    private record StaffResponse(String employeeCode, String fullName) {
    }

    private record BranchAccessResponse(
            String code,
            String name,
            boolean active,
            List<String> effectivePermissions
    ) {
        static BranchAccessResponse from(StaffBranchAccess access) {
            return new BranchAccessResponse(
                    access.code(),
                    access.name(),
                    access.active(),
                    access.effectivePermissions()
            );
        }
    }
}
