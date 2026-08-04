package com.gym.contract.api;

import java.util.Optional;

public interface ContractDirectory {
    Optional<ContractRef> findRefById(long id);

    Optional<ContractRef> findRefByCode(String code);
}
