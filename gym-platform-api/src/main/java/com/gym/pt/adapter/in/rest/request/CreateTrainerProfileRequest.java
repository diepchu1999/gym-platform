package com.gym.pt.adapter.in.rest.request;

import java.math.BigDecimal;

public record CreateTrainerProfileRequest(
        String employeeCode,
        String branchCode,
        String trainerTierCode,
        String specialties,
        BigDecimal pricePerSession,
        String currency
) {
}
