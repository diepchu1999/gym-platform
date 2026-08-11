package com.gym.promotion.adapter.out.persistence;

import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.api.PageResponse;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
class CouponReadAdapter implements ReadCouponPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CouponReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<CouponSource> findByCode(String code) {
        return findOne(CouponSqlPaths.FIND_BY_CODE, new MapSqlParameterSource("code", code));
    }

    @Override
    public Optional<CouponSource> lockByCode(String code) {
        return findOne(CouponSqlPaths.LOCK_BY_CODE, new MapSqlParameterSource("code", code));
    }

    @Override
    public Optional<CouponSource> findById(long id) {
        return findOne(CouponSqlPaths.FIND_BY_ID, new MapSqlParameterSource("id", id));
    }

    @Override
    public PageResponse<CouponSource> search(
            CouponStatus status,
            CouponScope appliesTo,
            String keyword,
            int pageIndex,
            int size
    ) {
        List<CouponSource> items = new ArrayList<>();
        long[] total = {0};
        jdbc.query(
                sql.load(CouponSqlPaths.SEARCH),
                new MapSqlParameterSource()
                        .addValue("status", status == null ? null : status.name())
                        .addValue("appliesTo", appliesTo == null ? null : appliesTo.name())
                        .addValue("keyword", keyword)
                        .addValue("limit", size)
                        .addValue("offset", pageIndex * size),
                rs -> {
                    total[0] = rs.getLong("total_count");
                    items.add(CouponRowMappers.coupon(rs, items.size()));
                }
        );
        return PageResponse.ofPageIndex(List.copyOf(items), total[0], pageIndex, size);
    }

    @Override
    public Optional<ReservationSource> findReservation(long orderId, long couponId) {
        List<ReservationSource> rows = jdbc.query(
                sql.load(CouponSqlPaths.FIND_RESERVATION),
                new MapSqlParameterSource()
                        .addValue("orderId", orderId)
                        .addValue("couponId", couponId),
                CouponRowMappers::reservation
        );
        return rows.stream().findFirst();
    }

    private Optional<CouponSource> findOne(String path, MapSqlParameterSource params) {
        return jdbc.query(sql.load(path), params, CouponRowMappers::coupon)
                .stream()
                .findFirst();
    }
}
