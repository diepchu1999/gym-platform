package com.gym.payment.adapter.out.persistence;

import com.gym.payment.application.port.out.WriteRefundPort;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class RefundWriteAdapter implements WriteRefundPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    RefundWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<InsertedRefund> insertPending(NewRefund refund) {
        List<InsertedRefund> rows = jdbc.query(
                sql.load(RefundSqlPaths.INSERT_PENDING),
                new MapSqlParameterSource()
                        .addValue("orderId", refund.orderId(), Types.BIGINT)
                        .addValue("branchId", refund.branchId(), Types.BIGINT)
                        .addValue("interruptionCode", refund.sourceInterruptionCode(), Types.VARCHAR)
                        .addValue("approvedByStaffId", refund.approvedByStaffId(), Types.BIGINT)
                        .addValue("amount", refund.amount(), Types.NUMERIC)
                        .addValue("reason", refund.reason(), Types.VARCHAR),
                (rs, rowNum) -> new InsertedRefund(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "refund_code")
                )
        );
        return rows.stream().findFirst();
    }

    @Override
    public void insertAllocations(long refundId, List<NewAllocation> allocations) {
        SqlParameterSource[] batch = allocations.stream()
                .map(allocation -> new MapSqlParameterSource()
                        .addValue("refundId", refundId, Types.BIGINT)
                        .addValue("paymentId", allocation.paymentId(), Types.BIGINT)
                        .addValue("amount", allocation.amount(), Types.NUMERIC))
                .toArray(SqlParameterSource[]::new);
        int[] updated = jdbc.batchUpdate(
                sql.load(RefundSqlPaths.INSERT_ALLOCATION),
                batch
        );
        if (updated.length != allocations.size()) {
            throw new IllegalStateException("Not all refund allocations were inserted");
        }
    }

    @Override
    public SettlementSummary complete(
            String refundCode,
            long completedByStaffId,
            String completionNote,
            OffsetDateTime completedAt
    ) {
        SettlementSummary summary = jdbc.queryForObject(
                sql.load(RefundSqlPaths.COMPLETE),
                new MapSqlParameterSource()
                        .addValue("refundCode", refundCode, Types.VARCHAR)
                        .addValue("completedByStaffId", completedByStaffId, Types.BIGINT)
                        .addValue("completionNote", completionNote, Types.VARCHAR)
                        .addValue("completedAt", completedAt, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new SettlementSummary(
                        Rows.intValue(rs, "completed_refunds"),
                        Rows.intValue(rs, "updated_payments"),
                        Rows.intValue(rs, "updated_orders")
                )
        );
        if (summary == null) {
            throw new IllegalStateException("Refund settlement returned no summary");
        }
        return summary;
    }
}
