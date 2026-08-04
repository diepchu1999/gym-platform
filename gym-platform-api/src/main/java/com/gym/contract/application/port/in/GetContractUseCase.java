package com.gym.contract.application.port.in;

import com.gym.contract.application.query.GetContractQuery;
import com.gym.contract.application.view.ContractDetail;

@FunctionalInterface
public interface GetContractUseCase {
    ContractDetail handle(GetContractQuery query);
}
