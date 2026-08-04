package com.gym.membership.adapter.out.persistence;

import com.gym.membership.application.port.out.WriteMembershipPort;
import com.gym.membership.domain.MembershipStatus;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
class MembershipWriteAdapter implements WriteMembershipPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    MembershipWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedMembership insert(NewMembership membership) {
        InsertedMembership inserted = jdbc.queryForObject(
                sql.load(MembershipSqlPaths.INSERT_MEMBERSHIP),
                parameters(membership),
                (rs, rowNum) -> new InsertedMembership(
                        rs.getLong("id"),
                        rs.getString("code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Membership insert returned no reference");
        }
        return inserted;
    }

    @Override
    public Optional<InsertedMembership> insertPaid(NewMembership membership) {
        List<InsertedMembership> inserted = jdbc.query(
                sql.load(MembershipSqlPaths.INSERT_PAID_MEMBERSHIP),
                parameters(membership),
                (rs, rowNum) -> new InsertedMembership(
                        rs.getLong("id"),
                        rs.getString("code")
                )
        );
        return inserted.stream().findFirst();
    }

    private static MapSqlParameterSource parameters(NewMembership membership) {
        return new MapSqlParameterSource()
                .addValue("memberId", membership.memberId(), Types.BIGINT)
                .addValue("packagePlanId", membership.packagePlanId(), Types.BIGINT)
                .addValue("contractId", membership.contractId(), Types.BIGINT)
                .addValue("saleBranchId", membership.saleBranchId(), Types.BIGINT)
                .addValue("status", membership.status().name(), Types.VARCHAR)
                .addValue("effectiveFrom", membership.effectiveFrom(), Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("effectiveTo", membership.effectiveTo(), Types.TIMESTAMP_WITH_TIMEZONE);
    }

    @Override
    public int updateStatus(String code, MembershipStatus expectedStatus, MembershipStatus targetStatus) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("code", code, Types.VARCHAR)
                .addValue("expectedStatus", expectedStatus.name(), Types.VARCHAR)
                .addValue("status", targetStatus.name(), Types.VARCHAR);

        return jdbc.update(sql.load(MembershipSqlPaths.UPDATE_MEMBERSHIP_STATUS), params);
    }
}
