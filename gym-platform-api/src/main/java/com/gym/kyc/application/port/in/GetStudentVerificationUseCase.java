package com.gym.kyc.application.port.in;

import com.gym.kyc.application.query.GetStudentVerificationQuery;
import com.gym.kyc.application.view.StudentVerificationDetail;

@FunctionalInterface
public interface GetStudentVerificationUseCase {
    StudentVerificationDetail handle(GetStudentVerificationQuery query);
}
