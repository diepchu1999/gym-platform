package com.gym.kyc.application.port.in;

import com.gym.kyc.application.command.RequestKycResubmissionCommand;
import com.gym.kyc.application.view.KycRequestDetail;

@FunctionalInterface
public interface RequestKycResubmissionUseCase {
    KycRequestDetail handle(RequestKycResubmissionCommand command);
}
