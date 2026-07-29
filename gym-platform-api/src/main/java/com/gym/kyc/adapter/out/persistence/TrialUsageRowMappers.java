package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.domain.TrialUsage;
import com.gym.kyc.domain.TrialUsageStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class TrialUsageRowMappers {
    static final RowMapper<TrialUsage> TRIAL_USAGE = (rs, rowNum) -> TrialUsage.of(
            Rows.longValue(rs, "id"),
            Rows.longValue(rs, "member_id"),
            Rows.string(rs, "identity_number_hash"),
            Rows.dateTime(rs, "trial_started_at"),
            Rows.dateTime(rs, "trial_ended_at"),
            TrialUsageStatus.valueOf(Rows.string(rs, "status")),
            Rows.dateTime(rs, "created_at"),
            Rows.dateTime(rs, "updated_at")
    );

    private TrialUsageRowMappers() {
    }
}
