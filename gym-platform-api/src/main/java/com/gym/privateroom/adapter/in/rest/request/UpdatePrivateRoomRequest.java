package com.gym.privateroom.adapter.in.rest.request;

import java.math.BigDecimal;

public record UpdatePrivateRoomRequest(
        String name,
        Integer capacity,
        BigDecimal hourlyPrice,
        String currency
) {
}
