package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.application.port.out.ReadStudentVerificationPort;
import com.gym.kyc.domain.StudentVerification;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class StudentVerificationReadAdapter implements ReadStudentVerificationPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    StudentVerificationReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<StudentVerification> getByCode(String verificationCode) {
        try {
            StudentVerification verification = jdbc.queryForObject(
                    sql.load(StudentVerificationSqlPaths.GET_BY_CODE),
                    new MapSqlParameterSource("verificationCode", verificationCode),
                    StudentVerificationRowMappers.STUDENT_VERIFICATION
            );
            return Optional.ofNullable(verification);
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<StudentVerification> listByMemberId(long memberId) {
        return jdbc.query(
                sql.load(StudentVerificationSqlPaths.LIST_BY_MEMBER_ID),
                new MapSqlParameterSource("memberId", memberId),
                StudentVerificationRowMappers.STUDENT_VERIFICATION
        );
    }

    @Override
    public boolean existsApprovedAt(long memberId, OffsetDateTime at) {
        Boolean exists = jdbc.queryForObject(
                sql.load(StudentVerificationSqlPaths.EXISTS_APPROVED_AT),
                new MapSqlParameterSource()
                        .addValue("memberId", memberId)
                        .addValue("at", at),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }
}
