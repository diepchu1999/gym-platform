package com.gym.kyc.application.port.in;

import com.gym.kyc.application.command.ApproveKycRequestCommand;
import com.gym.kyc.application.view.KycRequestDetail;

@FunctionalInterface
public interface ApproveKycRequestUseCase {
    KycRequestDetail handle(ApproveKycRequestCommand command);
}
