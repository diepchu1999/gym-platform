package com.gym.kyc.application.port.in;

import com.gym.kyc.application.command.ApproveStudentVerificationCommand;
import com.gym.kyc.application.view.StudentVerificationDetail;

@FunctionalInterface
public interface ApproveStudentVerificationUseCase {
    StudentVerificationDetail handle(ApproveStudentVerificationCommand command);
}
