package com.gym.kyc.application.port.in;

import com.gym.kyc.application.command.RejectKycRequestCommand;
import com.gym.kyc.application.view.KycRequestDetail;

@FunctionalInterface
public interface RejectKycRequestUseCase {
    KycRequestDetail handle(RejectKycRequestCommand command);
}
