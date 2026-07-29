package com.gym.kyc.application.port.in;

import com.gym.kyc.application.command.SubmitKycRequestCommand;
import com.gym.kyc.application.view.KycRequestDetail;

@FunctionalInterface
public interface SubmitKycRequestUseCase {
    KycRequestDetail handle(SubmitKycRequestCommand command);
}
