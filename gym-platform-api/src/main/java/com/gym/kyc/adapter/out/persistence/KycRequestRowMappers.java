package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.domain.IdentityType;
import com.gym.kyc.domain.KycRequest;
import com.gym.kyc.domain.KycRequestStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class KycRequestRowMappers {
    static final RowMapper<KycRequest> KYC_REQUEST = (rs, rowNum) -> KycRequest.of(
            Rows.longValue(rs, "id"),
            Rows.string(rs, "request_code"),
            Rows.longValue(rs, "member_id"),
            IdentityType.valueOf(Rows.string(rs, "identity_type")),
            Rows.string(rs, "identity_number_masked"),
            Rows.string(rs, "identity_number_hash"),
            Rows.string(rs, "front_image_key"),
            Rows.string(rs, "back_image_key"),
            KycRequestStatus.valueOf(Rows.string(rs, "status")),
            Rows.dateTime(rs, "submitted_at"),
            Rows.longOrNull(rs, "reviewed_by"),
            Rows.dateTime(rs, "reviewed_at"),
            Rows.string(rs, "rejection_reason"),
            Rows.dateTime(rs, "created_at"),
            Rows.dateTime(rs, "updated_at")
    );

    private KycRequestRowMappers() {
    }
}
