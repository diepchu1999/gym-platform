package com.gym.payment.adapter.out.persistence;

import com.gym.payment.application.port.out.ReadPaymentPort;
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
class PaymentReadAdapter implements ReadPaymentPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    PaymentReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<PaymentSource> findByCode(String code) {
        return find(
                PaymentSqlPaths.FIND_BY_CODE,
                new MapSqlParameterSource("paymentCode", code)
        );
    }

    @Override
    public Optional<PaymentSource> findById(long id) {
        return find(PaymentSqlPaths.FIND_BY_ID, new MapSqlParameterSource("id", id));
    }

    @Override
    public Optional<PaymentSource> findByIdempotencyKey(String idempotencyKey) {
        return find(
                PaymentSqlPaths.FIND_BY_IDEMPOTENCY_KEY,
                new MapSqlParameterSource("idempotencyKey", idempotencyKey)
        );
    }

    @Override
    public Optional<PaymentSource> findLiveByOrderId(long orderId) {
        return find(
                PaymentSqlPaths.FIND_LIVE_BY_ORDER_ID,
                new MapSqlParameterSource("orderId", orderId)
        );
    }

    @Override
    public Optional<PaymentSource> findByProviderTransaction(
            String provider,
            String providerTransactionId
    ) {
        return find(
                PaymentSqlPaths.FIND_BY_PROVIDER_TRANSACTION,
                new MapSqlParameterSource()
                        .addValue("provider", provider)
                        .addValue("providerTransactionId", providerTransactionId)
        );
    }

    @Override
    public PageResponse<PaymentSource> search(SearchCriteria criteria) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("branchId", criteria.branchId())
                .addValue(
                        "status",
                        criteria.status() == null ? null : criteria.status().name(),
                        Types.VARCHAR
                )
                .addValue(
                        "paymentMethod",
                        criteria.paymentMethod() == null ? null : criteria.paymentMethod().name(),
                        Types.VARCHAR
                )
                .addValue("size", criteria.size())
                .addValue("offset", (long) criteria.pageIndex() * criteria.size());
        List<SearchRow> rows = jdbc.query(
                sql.load(PaymentSqlPaths.SEARCH),
                parameters,
                (rs, rowNum) -> new SearchRow(
                        PaymentRowMappers.PAYMENT_SOURCE.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(SearchRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    private Optional<PaymentSource> find(String path, MapSqlParameterSource parameters) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    parameters,
                    PaymentRowMappers.PAYMENT_SOURCE
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private record SearchRow(PaymentSource source, long total) {
    }
}
