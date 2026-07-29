package com.gym.kyc.application.port.in;

import com.gym.kyc.application.command.RejectStudentVerificationCommand;
import com.gym.kyc.application.view.StudentVerificationDetail;

@FunctionalInterface
public interface RejectStudentVerificationUseCase {
    StudentVerificationDetail handle(RejectStudentVerificationCommand command);
}
