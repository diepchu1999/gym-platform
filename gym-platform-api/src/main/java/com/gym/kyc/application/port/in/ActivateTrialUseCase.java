package com.gym.kyc.application.port.in;

import com.gym.kyc.application.command.ActivateTrialCommand;
import com.gym.kyc.application.view.TrialActivationDetail;

public interface ActivateTrialUseCase {
    TrialActivationDetail handle(ActivateTrialCommand command);
}
