package com.gym.rating.adapter.out.persistence;

import com.gym.rating.application.port.out.ReadRatingPort;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class RatingRowMappers {
    static final RowMapper<ReadRatingPort.RatingSource> RATING = (rs, rowNum) ->
            new ReadRatingPort.RatingSource(
                    Rows.longValue(rs, "id"),
                    Rows.longValue(rs, "subject_id"),
                    Rows.longValue(rs, "author_member_id"),
                    Rows.longValue(rs, "booking_id"),
                    Rows.intValue(rs, "rating"),
                    Rows.string(rs, "comment"),
                    rs.getBoolean("author_visible_to_subject"),
                    Rows.dateTime(rs, "created_at")
            );

    private RatingRowMappers() {
    }
}
