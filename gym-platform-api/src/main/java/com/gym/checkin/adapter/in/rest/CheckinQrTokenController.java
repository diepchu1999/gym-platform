package com.gym.checkin.adapter.in.rest;

import com.gym.checkin.adapter.in.rest.request.IssueCheckinQrTokenRequest;
import com.gym.checkin.adapter.in.rest.request.ScanCheckinRequest;
import com.gym.checkin.adapter.in.rest.response.CheckinQrTokenResponse;
import com.gym.checkin.adapter.in.rest.response.CheckinScanResponse;
import com.gym.checkin.application.command.IssueCheckinQrTokenCommand;
import com.gym.checkin.application.command.ScanCheckinCommand;
import com.gym.checkin.application.port.in.IssueCheckinQrTokenUseCase;
import com.gym.checkin.application.port.in.ScanCheckinUseCase;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.ApiResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/checkins")
class CheckinQrTokenController {
    private final IssueCheckinQrTokenUseCase issueCheckinQrTokenUseCase;
    private final ScanCheckinUseCase scanCheckinUseCase;
    private final BranchAuthorizationService authorizationService;

    CheckinQrTokenController(
            IssueCheckinQrTokenUseCase issueCheckinQrTokenUseCase,
            ScanCheckinUseCase scanCheckinUseCase,
            BranchAuthorizationService authorizationService
    ) {
        this.issueCheckinQrTokenUseCase = issueCheckinQrTokenUseCase;
        this.scanCheckinUseCase = scanCheckinUseCase;
        this.authorizationService = authorizationService;
    }

    @PostMapping("/qr-tokens")
    ApiResponse<CheckinQrTokenResponse> issue(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody IssueCheckinQrTokenRequest request
    ) {
        IssueCheckinQrTokenCommand command = IssueCheckinQrTokenCommand.from(
                request.memberCode(),
                request.branchCode()
        );
        authorizationService.requireBranchPermission(
                jwt.getSubject(),
                command.branchCode(),
                SecurityPermission.CHECKIN_SUPPORT
        );
        CheckinQrTokenResponse response = CheckinQrTokenResponse.fromDomain(
                issueCheckinQrTokenUseCase.handle(command)
        );
        return ApiResponse.success("CHECKIN_QR_TOKEN_CREATED", "Check-in QR token created", response);
    }

    @PostMapping("/scan")
    ApiResponse<CheckinScanResponse> scan(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody ScanCheckinRequest request
    ) {
        ScanCheckinCommand command = ScanCheckinCommand.from(
                request.nonce(),
                request.branchCode(),
                request.deviceId()
        );
        authorizationService.requireBranchPermission(
                jwt.getSubject(),
                command.branchCode(),
                SecurityPermission.CHECKIN_SUPPORT
        );
        CheckinScanResponse response = CheckinScanResponse.fromDomain(scanCheckinUseCase.handle(command));
        return ApiResponse.success("CHECKIN_SCAN_COMPLETED", "Check-in scan completed", response);
    }
}
