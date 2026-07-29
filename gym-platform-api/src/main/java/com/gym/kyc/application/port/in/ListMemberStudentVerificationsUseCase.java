package com.gym.kyc.application.port.in;

import com.gym.kyc.application.query.ListMemberStudentVerificationsQuery;
import com.gym.kyc.application.view.StudentVerificationDetail;

import java.util.List;

@FunctionalInterface
public interface ListMemberStudentVerificationsUseCase {
    List<StudentVerificationDetail> handle(ListMemberStudentVerificationsQuery query);
}
