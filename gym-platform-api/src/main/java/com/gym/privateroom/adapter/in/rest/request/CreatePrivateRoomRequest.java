package com.gym.privateroom.adapter.in.rest.request;

import java.math.BigDecimal;

public record CreatePrivateRoomRequest(
        String branchCode,
        String branchRoomCode,
        String name,
        Integer capacity,
        BigDecimal hourlyPrice,
        String currency
) {
}
