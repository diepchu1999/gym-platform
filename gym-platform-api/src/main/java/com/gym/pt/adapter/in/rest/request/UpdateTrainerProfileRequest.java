package com.gym.pt.adapter.in.rest.request;

import java.math.BigDecimal;

public record UpdateTrainerProfileRequest(
        String trainerTierCode,
        String specialties,
        BigDecimal pricePerSession,
        String currency,
        String status
) {
}
