package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.application.port.out.WriteKycRequestPort;
import com.gym.kyc.domain.KycRequestStatus;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;

@Repository
class KycRequestWriteAdapter implements WriteKycRequestPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    KycRequestWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public String insert(NewKycRequest request) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("memberId", request.memberId(), Types.BIGINT)
                .addValue("identityType", request.identityType().name(), Types.VARCHAR)
                .addValue("identityNumberMasked", request.identityNumberMasked(), Types.VARCHAR)
                .addValue("identityNumberHash", request.identityNumberHash(), Types.VARCHAR)
                .addValue("frontImageKey", request.frontImageKey(), Types.VARCHAR)
                .addValue("backImageKey", request.backImageKey(), Types.VARCHAR)
                .addValue("status", request.status().name(), Types.VARCHAR)
                .addValue("submittedAt", request.submittedAt(), Types.TIMESTAMP_WITH_TIMEZONE);

        String requestCode = jdbc.queryForObject(
                sql.load(KycRequestSqlPaths.INSERT),
                params,
                String.class
        );
        if (requestCode == null) {
            throw new IllegalStateException("KYC request insert did not return request code");
        }
        return requestCode;
    }

    @Override
    public int updateReview(
            String requestCode,
            KycRequestStatus expectedStatus,
            KycRequestStatus targetStatus,
            long reviewedBy,
            OffsetDateTime reviewedAt,
            String rejectionReason
    ) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("requestCode", requestCode, Types.VARCHAR)
                .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                .addValue("status", targetStatus.name(), Types.VARCHAR)
                .addValue("reviewedBy", reviewedBy, Types.BIGINT)
                .addValue("reviewedAt", reviewedAt, Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("rejectionReason", rejectionReason, Types.VARCHAR);
        return jdbc.update(sql.load(KycRequestSqlPaths.UPDATE_REVIEW), params);
    }
}
