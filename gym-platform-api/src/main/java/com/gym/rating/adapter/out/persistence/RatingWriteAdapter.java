package com.gym.rating.adapter.out.persistence;

import com.gym.rating.application.port.out.ReadRatingPort;
import com.gym.rating.application.port.out.WriteRatingPort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;

@Repository
class RatingWriteAdapter implements WriteRatingPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    RatingWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public ReadRatingPort.RatingSource insertPtRating(NewPtRating rating) {
        return jdbc.queryForObject(
                sql.load(RatingSqlPaths.INSERT_PT_RATING),
                new MapSqlParameterSource()
                        .addValue("trainerId", rating.trainerId(), Types.BIGINT)
                        .addValue("authorMemberId", rating.authorMemberId(), Types.BIGINT)
                        .addValue("bookingId", rating.bookingId(), Types.BIGINT)
                        .addValue("branchId", rating.branchId(), Types.BIGINT)
                        .addValue("rating", rating.rating(), Types.INTEGER)
                        .addValue("comment", rating.comment(), Types.VARCHAR)
                        .addValue(
                                "authorVisibleToSubject",
                                rating.authorVisibleToSubject(),
                                Types.BOOLEAN
                        ),
                RatingRowMappers.RATING
        );
    }
}
