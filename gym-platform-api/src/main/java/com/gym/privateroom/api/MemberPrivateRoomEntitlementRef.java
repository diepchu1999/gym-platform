package com.gym.privateroom.api;

import java.time.LocalDate;

public record MemberPrivateRoomEntitlementRef(
        boolean vip,
        LocalDate month,
        int totalMinutes,
        int usedMinutes,
        int reservedMinutes,
        int remainingMinutes
) {
}
