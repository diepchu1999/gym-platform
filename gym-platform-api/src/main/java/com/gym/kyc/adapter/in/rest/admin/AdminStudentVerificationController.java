package com.gym.kyc.adapter.in.rest.admin;

import com.gym.kyc.adapter.in.rest.admin.request.ApproveStudentVerificationRequest;
import com.gym.kyc.adapter.in.rest.admin.request.SubmitStudentVerificationRequest;
import com.gym.kyc.adapter.in.rest.admin.response.StudentVerificationResponse;
import com.gym.kyc.application.command.ApproveStudentVerificationCommand;
import com.gym.kyc.application.command.RejectStudentVerificationCommand;
import com.gym.kyc.application.command.SubmitStudentVerificationCommand;
import com.gym.kyc.application.port.in.ApproveStudentVerificationUseCase;
import com.gym.kyc.application.port.in.GetStudentVerificationUseCase;
import com.gym.kyc.application.port.in.ListMemberStudentVerificationsUseCase;
import com.gym.kyc.application.port.in.RejectStudentVerificationUseCase;
import com.gym.kyc.application.port.in.SubmitStudentVerificationUseCase;
import com.gym.kyc.application.query.GetStudentVerificationQuery;
import com.gym.kyc.application.query.ListMemberStudentVerificationsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.ListResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
class AdminStudentVerificationController {
    private final SubmitStudentVerificationUseCase submitStudentVerification;
    private final GetStudentVerificationUseCase getStudentVerification;
    private final ListMemberStudentVerificationsUseCase listMemberStudentVerifications;
    private final ApproveStudentVerificationUseCase approveStudentVerification;
    private final RejectStudentVerificationUseCase rejectStudentVerification;

    AdminStudentVerificationController(
            SubmitStudentVerificationUseCase submitStudentVerification,
            GetStudentVerificationUseCase getStudentVerification,
            ListMemberStudentVerificationsUseCase listMemberStudentVerifications,
            ApproveStudentVerificationUseCase approveStudentVerification,
            RejectStudentVerificationUseCase rejectStudentVerification
    ) {
        this.submitStudentVerification = submitStudentVerification;
        this.getStudentVerification = getStudentVerification;
        this.listMemberStudentVerifications = listMemberStudentVerifications;
        this.approveStudentVerification = approveStudentVerification;
        this.rejectStudentVerification = rejectStudentVerification;
    }

    @PostMapping("/members/{memberCode}/student-verifications")
    ApiResponse<StudentVerificationResponse> submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String memberCode,
            @RequestBody SubmitStudentVerificationRequest request
    ) {
        SubmitStudentVerificationCommand command = SubmitStudentVerificationCommand.from(
                memberCode,
                request.schoolName(),
                request.studentCardImageKey(),
                jwt.getSubject()
        );
        return ApiResponse.success(
                "STUDENT_VERIFICATION_SUBMITTED",
                "Student verification submitted",
                StudentVerificationResponse.fromDomain(
                        submitStudentVerification.handle(command)
                )
        );
    }

    @GetMapping("/members/{memberCode}/student-verifications")
    ApiResponse<ListResponse<StudentVerificationResponse>> listByMember(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String memberCode
    ) {
        ListResponse<StudentVerificationResponse> result = ListResponse.of(
                listMemberStudentVerifications.handle(
                                ListMemberStudentVerificationsQuery.from(
                                        memberCode,
                                        jwt.getSubject()
                                )
                        ).stream()
                        .map(StudentVerificationResponse::fromDomain)
                        .toList()
        );
        return ApiResponse.success(
                "STUDENT_VERIFICATIONS_FETCHED",
                "Student verifications fetched",
                result
        );
    }

    @GetMapping("/student-verifications/{verificationCode}")
    ApiResponse<StudentVerificationResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String verificationCode
    ) {
        return ApiResponse.success(
                "STUDENT_VERIFICATION_FETCHED",
                "Student verification fetched",
                StudentVerificationResponse.fromDomain(
                        getStudentVerification.handle(
                                GetStudentVerificationQuery.from(
                                        verificationCode,
                                        jwt.getSubject()
                                )
                        )
                )
        );
    }

    @PostMapping("/student-verifications/{verificationCode}/approve")
    ApiResponse<StudentVerificationResponse> approve(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String verificationCode,
            @RequestBody(required = false) ApproveStudentVerificationRequest request
    ) {
        String expiredAt = request == null ? null : request.expiredAt();
        return ApiResponse.success(
                "STUDENT_VERIFICATION_APPROVED",
                "Student verification approved",
                StudentVerificationResponse.fromDomain(
                        approveStudentVerification.handle(
                                ApproveStudentVerificationCommand.from(
                                        verificationCode,
                                        expiredAt,
                                        jwt.getSubject()
                                )
                        )
                )
        );
    }

    @PostMapping("/student-verifications/{verificationCode}/reject")
    ApiResponse<StudentVerificationResponse> reject(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String verificationCode
    ) {
        return ApiResponse.success(
                "STUDENT_VERIFICATION_REJECTED",
                "Student verification rejected",
                StudentVerificationResponse.fromDomain(
                        rejectStudentVerification.handle(
                                RejectStudentVerificationCommand.from(
                                        verificationCode,
                                        jwt.getSubject()
                                )
                        )
                )
        );
    }
}
