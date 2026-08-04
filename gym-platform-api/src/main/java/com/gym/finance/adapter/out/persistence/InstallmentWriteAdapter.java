package com.gym.finance.adapter.out.persistence;

import com.gym.finance.application.port.out.WriteInstallmentPort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class InstallmentWriteAdapter implements WriteInstallmentPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    InstallmentWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<InsertedInstallment> insertDraft(NewInstallment installment) {
        List<InsertedInstallment> inserted = jdbc.query(
                sql.load(InstallmentSqlPaths.INSERT_DRAFT),
                new MapSqlParameterSource()
                        .addValue("orderId", installment.orderId())
                        .addValue("provider", installment.provider())
                        .addValue("amount", installment.amount()),
                (rs, rowNum) -> new InsertedInstallment(
                        rs.getLong("id"),
                        rs.getString("application_code")
                )
        );
        return inserted.stream().findFirst();
    }

    @Override
    public int submit(String applicationCode, OffsetDateTime submittedAt) {
        return jdbc.update(
                sql.load(InstallmentSqlPaths.SUBMIT),
                new MapSqlParameterSource()
                        .addValue("applicationCode", applicationCode)
                        .addValue("submittedAt", submittedAt)
        );
    }

    @Override
    public int markPendingProviderApproval(String applicationCode) {
        return updateCodeOnly(
                InstallmentSqlPaths.MARK_PENDING_PROVIDER_APPROVAL,
                applicationCode
        );
    }

    @Override
    public int approve(
            String applicationCode,
            String providerApplicationCode,
            OffsetDateTime approvedAt
    ) {
        return jdbc.update(
                sql.load(InstallmentSqlPaths.APPROVE),
                new MapSqlParameterSource()
                        .addValue("applicationCode", applicationCode)
                        .addValue("providerApplicationCode", providerApplicationCode)
                        .addValue("approvedAt", approvedAt)
        );
    }

    @Override
    public int reject(String applicationCode, String reason) {
        return jdbc.update(
                sql.load(InstallmentSqlPaths.REJECT),
                new MapSqlParameterSource()
                        .addValue("applicationCode", applicationCode)
                        .addValue("reason", reason)
        );
    }

    @Override
    public int disburse(String applicationCode) {
        return updateCodeOnly(InstallmentSqlPaths.DISBURSE, applicationCode);
    }

    private int updateCodeOnly(String path, String applicationCode) {
        return jdbc.update(
                sql.load(path),
                new MapSqlParameterSource("applicationCode", applicationCode)
        );
    }
}
