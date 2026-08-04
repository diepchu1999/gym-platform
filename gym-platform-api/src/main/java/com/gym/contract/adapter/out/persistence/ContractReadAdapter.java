package com.gym.contract.adapter.out.persistence;

import com.gym.contract.application.port.out.ReadContractPort;
import com.gym.contract.domain.Contract;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
class ContractReadAdapter implements ReadContractPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    ContractReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<Contract> findById(long id) {
        return find(ContractSqlPaths.FIND_BY_ID, new MapSqlParameterSource("id", id));
    }

    @Override
    public Optional<Contract> findByCode(String code) {
        return find(
                ContractSqlPaths.FIND_BY_CODE,
                new MapSqlParameterSource("contractCode", code)
        );
    }

    private Optional<Contract> find(String path, MapSqlParameterSource parameters) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    parameters,
                    ContractRowMappers.CONTRACT
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }
}
