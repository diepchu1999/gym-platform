package com.gym.finance.application.port.out;

import com.gym.finance.domain.InstallmentApplication;

import java.util.Optional;

public interface ReadInstallmentPort {
    Optional<InstallmentApplication> findByCode(String applicationCode);

    Optional<InstallmentApplication> findLiveByOrderId(long orderId);
}
