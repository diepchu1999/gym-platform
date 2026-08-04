package com.gym.contract.application.port.out;

import com.gym.contract.domain.Contract;

import java.util.Optional;

public interface ReadContractPort {
    Optional<Contract> findById(long id);

    Optional<Contract> findByCode(String code);
}
