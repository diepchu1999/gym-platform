package com.gym.contract.adapter.out.persistence;

import com.gym.contract.application.port.out.WriteContractPort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;

@Repository
class ContractWriteAdapter implements WriteContractPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    ContractWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedContract insert(NewContract contract) {
        InsertedContract inserted = jdbc.queryForObject(
                sql.load(ContractSqlPaths.INSERT),
                new MapSqlParameterSource()
                        .addValue("memberId", contract.memberId())
                        .addValue("packagePlanId", contract.packagePlanId())
                        .addValue("saleBranchId", contract.saleBranchId())
                        .addValue("totalAmount", contract.totalAmount())
                        .addValue("currency", contract.currency()),
                (rs, rowNum) -> new InsertedContract(
                        rs.getLong("id"),
                        rs.getString("contract_code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Contract insert returned no reference");
        }
        return inserted;
    }

    @Override
    public int moveDraftToPendingSignature(String code) {
        return jdbc.update(
                sql.load(ContractSqlPaths.MOVE_DRAFT_TO_PENDING_SIGNATURE),
                new MapSqlParameterSource("contractCode", code)
        );
    }

    @Override
    public int signPendingContract(String code, OffsetDateTime signedAt) {
        return jdbc.update(
                sql.load(ContractSqlPaths.SIGN_PENDING),
                new MapSqlParameterSource()
                        .addValue("contractCode", code)
                        .addValue("signedAt", signedAt)
        );
    }

    @Override
    public int activateSignedPendingContract(
            String code,
            OffsetDateTime effectiveFrom,
            OffsetDateTime effectiveTo
    ) {
        return jdbc.update(
                sql.load(ContractSqlPaths.ACTIVATE_SIGNED_PENDING),
                new MapSqlParameterSource()
                        .addValue("contractCode", code)
                        .addValue("effectiveFrom", effectiveFrom)
                        .addValue("effectiveTo", effectiveTo)
        );
    }
}
