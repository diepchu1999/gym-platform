package com.gym.finance.adapter.out.persistence;

import com.gym.finance.application.port.out.ReadInstallmentPort;
import com.gym.finance.domain.InstallmentApplication;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class InstallmentReadAdapter implements ReadInstallmentPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    InstallmentReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<InstallmentApplication> findByCode(String applicationCode) {
        return find(
                InstallmentSqlPaths.FIND_BY_CODE,
                new MapSqlParameterSource("applicationCode", applicationCode)
        );
    }

    @Override
    public Optional<InstallmentApplication> findLiveByOrderId(long orderId) {
        return find(
                InstallmentSqlPaths.FIND_LIVE_BY_ORDER_ID,
                new MapSqlParameterSource("orderId", orderId)
        );
    }

    private Optional<InstallmentApplication> find(
            String path,
            MapSqlParameterSource parameters
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    parameters,
                    InstallmentRowMappers.INSTALLMENT
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }
}
