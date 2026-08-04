package com.gym.payment.adapter.out.persistence;

import com.gym.payment.application.port.out.ReadCustomerOrderPort;
import com.gym.payment.domain.CustomerOrder;
import com.gym.payment.domain.CustomerOrderItem;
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
class CustomerOrderReadAdapter implements ReadCustomerOrderPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CustomerOrderReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<CustomerOrder> findByCode(String code) {
        return find(
                CustomerOrderSqlPaths.FIND_BY_CODE,
                new MapSqlParameterSource("orderCode", code)
        );
    }

    @Override
    public Optional<CustomerOrder> findById(long id) {
        return find(
                CustomerOrderSqlPaths.FIND_BY_ID,
                new MapSqlParameterSource("id", id)
        );
    }

    @Override
    public Optional<CustomerOrder> findByIdempotencyKey(String idempotencyKey) {
        return find(
                CustomerOrderSqlPaths.FIND_BY_IDEMPOTENCY_KEY,
                new MapSqlParameterSource("idempotencyKey", idempotencyKey)
        );
    }

    @Override
    public List<CustomerOrderItem> listItems(long orderId) {
        return jdbc.query(
                sql.load(CustomerOrderSqlPaths.LIST_ITEMS),
                new MapSqlParameterSource("orderId", orderId),
                CustomerOrderRowMappers.CUSTOMER_ORDER_ITEM
        );
    }

    @Override
    public PageResponse<OrderListSource> search(SearchCriteria criteria) {
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("branchId", criteria.branchId())
                .addValue("memberId", criteria.memberId(), Types.BIGINT)
                .addValue(
                        "status",
                        criteria.status() == null ? null : criteria.status().name(),
                        Types.VARCHAR
                )
                .addValue("size", criteria.size())
                .addValue("offset", (long) criteria.pageIndex() * criteria.size());
        List<SearchRow> rows = jdbc.query(
                sql.load(CustomerOrderSqlPaths.SEARCH),
                parameters,
                (rs, rowNum) -> new SearchRow(
                        CustomerOrderRowMappers.ORDER_LIST_SOURCE.mapRow(rs, rowNum),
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

    private Optional<CustomerOrder> find(
            String path,
            MapSqlParameterSource parameters
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    parameters,
                    CustomerOrderRowMappers.CUSTOMER_ORDER
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private record SearchRow(OrderListSource source, long total) {
    }
}
