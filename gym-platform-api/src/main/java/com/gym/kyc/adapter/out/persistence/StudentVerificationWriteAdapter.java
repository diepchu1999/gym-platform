package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.application.port.out.WriteStudentVerificationPort;
import com.gym.kyc.domain.StudentVerificationStatus;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;

@Repository
class StudentVerificationWriteAdapter implements WriteStudentVerificationPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    StudentVerificationWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public String insert(NewStudentVerification verification) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("memberId", verification.memberId(), Types.BIGINT)
                .addValue("schoolName", verification.schoolName(), Types.VARCHAR)
                .addValue("studentCardImageKey", verification.studentCardImageKey(), Types.VARCHAR)
                .addValue("status", verification.status().name(), Types.VARCHAR);
        String verificationCode = jdbc.queryForObject(
                sql.load(StudentVerificationSqlPaths.INSERT),
                params,
                String.class
        );
        if (verificationCode == null) {
            throw new IllegalStateException("Student verification insert did not return verification code");
        }
        return verificationCode;
    }

    @Override
    public int updateReview(
            String verificationCode,
            StudentVerificationStatus expectedStatus,
            StudentVerificationStatus targetStatus,
            long reviewedBy,
            OffsetDateTime reviewedAt,
            OffsetDateTime expiredAt
    ) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("verificationCode", verificationCode, Types.VARCHAR)
                .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                .addValue("status", targetStatus.name(), Types.VARCHAR)
                .addValue("reviewedBy", reviewedBy, Types.BIGINT)
                .addValue("reviewedAt", reviewedAt, Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("expiredAt", expiredAt, Types.TIMESTAMP_WITH_TIMEZONE);
        return jdbc.update(sql.load(StudentVerificationSqlPaths.UPDATE_REVIEW), params);
    }
}
