package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.application.port.out.ReadKycRequestPort;
import com.gym.kyc.domain.KycRequest;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class KycRequestReadAdapter implements ReadKycRequestPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    KycRequestReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<KycRequest> getByCode(String requestCode) {
        try {
            KycRequest request = jdbc.queryForObject(
                    sql.load(KycRequestSqlPaths.GET_BY_CODE),
                    new MapSqlParameterSource("requestCode", requestCode),
                    KycRequestRowMappers.KYC_REQUEST
            );
            return Optional.ofNullable(request);
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    @Override
    public List<KycRequest> listByMemberId(long memberId) {
        return jdbc.query(
                sql.load(KycRequestSqlPaths.LIST_BY_MEMBER_ID),
                new MapSqlParameterSource("memberId", memberId),
                KycRequestRowMappers.KYC_REQUEST
        );
    }

    @Override
    public boolean existsApprovedByMemberId(long memberId) {
        Boolean exists = jdbc.queryForObject(
                sql.load(KycRequestSqlPaths.EXISTS_APPROVED_BY_MEMBER_ID),
                new MapSqlParameterSource("memberId", memberId),
                Boolean.class
        );
        return Boolean.TRUE.equals(exists);
    }

    @Override
    public Optional<KycRequest> findApprovedByMemberId(long memberId) {
        try {
            KycRequest request = jdbc.queryForObject(
                    sql.load(KycRequestSqlPaths.FIND_APPROVED_BY_MEMBER_ID),
                    new MapSqlParameterSource("memberId", memberId),
                    KycRequestRowMappers.KYC_REQUEST
            );
            return Optional.ofNullable(request);
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }
}
