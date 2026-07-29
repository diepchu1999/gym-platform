package com.gym.checkin.application.port.out;

import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinResult;
import com.gym.checkin.domain.CheckinType;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface WriteCheckinLogPort {
    Optional<Long> insertAllowed(NewCheckinLog log);

    void insertDenied(NewCheckinLog log);

    record NewCheckinLog(
            long memberId,
            long branchId,
            Long membershipId,
            CheckinType type,
            OffsetDateTime checkinTime,
            LocalDate checkinDate,
            CheckinResult result,
            CheckinDeniedReason deniedReason,
            String deviceId
    ) {
    }
}
