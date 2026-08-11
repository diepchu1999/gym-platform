package com.gym.rating.adapter.out.persistence;

import com.gym.rating.application.port.out.ReadRatingPort;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;

@Repository
class RatingReadAdapter implements ReadRatingPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    RatingReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public PageResponse<RatingSource> searchPtRatings(SearchCriteria criteria) {
        List<PageRow> rows = jdbc.query(
                sql.load(RatingSqlPaths.SEARCH_PT_RATINGS),
                new MapSqlParameterSource()
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("trainerId", criteria.trainerId(), Types.BIGINT)
                        .addValue("rating", criteria.rating(), Types.INTEGER)
                        .addValue("from", criteria.from(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("to", criteria.to(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue(
                                "offset",
                                (long) criteria.pageIndex() * criteria.size(),
                                Types.BIGINT
                        ),
                (rs, rowNum) -> new PageRow(
                        RatingRowMappers.RATING.mapRow(rs, rowNum),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(PageRow::rating).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    private record PageRow(RatingSource rating, long total) {
    }
}
