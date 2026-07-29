package com.gym.checkin.adapter.out.persistence;

import com.gym.checkin.domain.CheckinDeniedReason;
import com.gym.checkin.domain.CheckinLogEntry;
import com.gym.checkin.domain.CheckinResult;
import com.gym.checkin.domain.CheckinToken;
import com.gym.checkin.domain.CheckinTokenStatus;
import com.gym.checkin.domain.CheckinType;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class CheckinRowMappers {
    static final RowMapper<CheckinToken> CHECKIN_TOKEN = (rs, rowNum) -> CheckinToken.rehydrate(
            Rows.longValue(rs, "id"),
            Rows.longValue(rs, "member_id"),
            Rows.string(rs, "nonce"),
            Rows.dateTime(rs, "expires_at"),
            CheckinTokenStatus.valueOf(Rows.string(rs, "status"))
    );

    static final RowMapper<CheckinLogEntry> CHECKIN_LOG_ENTRY = (rs, rowNum) -> new CheckinLogEntry(
            Rows.longValue(rs, "member_id"),
            Rows.longValue(rs, "branch_id"),
            Rows.longOrNull(rs, "membership_id"),
            CheckinType.valueOf(Rows.string(rs, "checkin_type")),
            Rows.dateTime(rs, "checkin_time"),
            Rows.localDate(rs, "checkin_date"),
            CheckinResult.valueOf(Rows.string(rs, "result")),
            deniedReason(Rows.string(rs, "denied_reason")),
            Rows.string(rs, "device_id")
    );

    private CheckinRowMappers() {
    }

    private static CheckinDeniedReason deniedReason(String value) {
        return value == null ? null : CheckinDeniedReason.valueOf(value);
    }
}
