package com.gym.checkin.adapter.in.rest.response;

import com.gym.checkin.application.view.CheckinHistoryItem;
import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinResult;
import com.gym.checkin.domain.CheckinType;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record CheckinHistoryItemResponse(
        String memberCode,
        String memberName,
        String branchCode,
        String branchName,
        CheckinType checkinType,
        OffsetDateTime checkinTime,
        LocalDate checkinDate,
        CheckinResult result,
        CheckinDeniedReason deniedReason,
        String deviceId
) {
    public static CheckinHistoryItemResponse fromDomain(CheckinHistoryItem item) {
        return new CheckinHistoryItemResponse(
                item.memberCode(),
                item.memberName(),
                item.branchCode(),
                item.branchName(),
                item.checkinType(),
                item.checkinTime(),
                item.checkinDate(),
                item.result(),
                item.deniedReason(),
                item.deviceId()
        );
    }
}
