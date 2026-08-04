package com.gym.contract.application.port.in;

import com.gym.contract.application.command.SignContractCommand;
import com.gym.contract.application.view.ContractDetail;

@FunctionalInterface
public interface SignContractUseCase {
    ContractDetail handle(SignContractCommand command);
}
