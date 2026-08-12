package com.gym.payment.adapter.out.persistence;

import com.gym.payment.api.ManualRefundRef;
import com.gym.payment.application.port.out.ReadRefundPort;
import com.gym.payment.domain.PaymentMethod;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
class RefundReadAdapter implements ReadRefundPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    RefundReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<ManualRefundRef> findByCode(String refundCode) {
        return find(
                RefundSqlPaths.FIND_BY_CODE,
                new MapSqlParameterSource("refundCode", refundCode)
        );
    }

    @Override
    public Optional<ManualRefundRef> findBySourceInterruption(String interruptionCode) {
        return find(
                RefundSqlPaths.FIND_BY_SOURCE,
                new MapSqlParameterSource("interruptionCode", interruptionCode)
        );
    }

    @Override
    public PageResponse<ManualRefundRef> findPage(
            long branchId,
            String status,
            int pageIndex,
            int size
    ) {
        List<RefundRow> rows = jdbc.query(
                sql.load(RefundSqlPaths.SEARCH),
                new MapSqlParameterSource()
                        .addValue("branchId", branchId, Types.BIGINT)
                        .addValue("status", status, Types.VARCHAR)
                        .addValue("size", size, Types.INTEGER)
                        .addValue("offset", (long) pageIndex * size, Types.BIGINT),
                (rs, rowNum) -> new RefundRow(
                        refund(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(RefundRow::refund).toList(),
                total,
                pageIndex,
                size
        );
    }

    @Override
    public List<AvailablePayment> lockAvailablePayments(long orderId) {
        return jdbc.query(
                sql.load(RefundSqlPaths.LOCK_AVAILABLE_PAYMENTS),
                new MapSqlParameterSource("orderId", orderId),
                (rs, rowNum) -> new AvailablePayment(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "payment_code"),
                        PaymentMethod.valueOf(Rows.string(rs, "payment_method")),
                        Rows.bigDecimal(rs, "amount"),
                        Rows.bigDecimal(rs, "allocated_amount"),
                        Rows.string(rs, "currency"),
                        Rows.dateTime(rs, "paid_at")
                )
        );
    }

    private Optional<ManualRefundRef> find(
            String path,
            MapSqlParameterSource parameters
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path), parameters, RefundReadAdapter::refund
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private static ManualRefundRef refund(java.sql.ResultSet rs, int rowNum)
            throws java.sql.SQLException {
        return new ManualRefundRef(
                Rows.longValue(rs, "id"),
                Rows.string(rs, "refund_code"),
                Rows.longValue(rs, "order_id"),
                Rows.string(rs, "order_code"),
                Rows.longValue(rs, "branch_id"),
                Rows.string(rs, "source_interruption_code"),
                Rows.bigDecimal(rs, "amount"),
                Rows.string(rs, "currency"),
                Rows.string(rs, "reason"),
                Rows.string(rs, "status"),
                Rows.longValue(rs, "approved_by_staff_id"),
                Rows.longOrNull(rs, "completed_by_staff_id"),
                Rows.string(rs, "completion_note"),
                Rows.dateTime(rs, "refunded_at"),
                Rows.dateTime(rs, "created_at")
        );
    }

    private record RefundRow(ManualRefundRef refund, long total) {
    }
}
