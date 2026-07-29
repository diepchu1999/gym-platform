package com.gym.checkin.adapter.out.persistence;

import com.gym.checkin.application.port.out.ReadCheckinLogPort;
import com.gym.checkin.domain.CheckinLogEntry;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

@Repository
class CheckinLogReadAdapter implements ReadCheckinLogPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CheckinLogReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public PageResponse<CheckinLogEntry> listByMemberId(long memberId, int pageIndex, int size) {
        MapSqlParameterSource params = pagingParams(pageIndex, size)
                .addValue("memberId", memberId, Types.BIGINT);

        return queryPage(CheckinSqlPaths.LIST_CHECKINS_BY_MEMBER_ID, params, pageIndex, size);
    }

    @Override
    public PageResponse<CheckinLogEntry> listByBranchId(long branchId, int pageIndex, int size) {
        MapSqlParameterSource params = pagingParams(pageIndex, size)
                .addValue("branchId", branchId, Types.BIGINT);

        return queryPage(CheckinSqlPaths.LIST_CHECKINS_BY_BRANCH_ID, params, pageIndex, size);
    }

    private PageResponse<CheckinLogEntry> queryPage(
            String sqlPath,
            MapSqlParameterSource params,
            int pageIndex,
            int size
    ) {
        return jdbc.query(sql.load(sqlPath), params, rs -> {
            List<CheckinLogEntry> items = new ArrayList<>();
            long total = 0;
            while (rs.next()) {
                if (items.isEmpty()) {
                    total = Rows.longValue(rs, "total_count");
                }
                items.add(CheckinRowMappers.CHECKIN_LOG_ENTRY.mapRow(rs, items.size()));
            }
            return PageResponse.ofPageIndex(items, total, pageIndex, size);
        });
    }

    private static MapSqlParameterSource pagingParams(int pageIndex, int size) {
        return new MapSqlParameterSource()
                .addValue("size", size, Types.INTEGER)
                .addValue("offset", pageIndex * size, Types.INTEGER);
    }
}
