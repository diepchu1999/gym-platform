package com.gym.audit.adapter.out.persistence;

import com.gym.audit.application.port.out.ReadAuditLogPort;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;

@Repository
class AuditLogReadAdapter implements ReadAuditLogPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    AuditLogReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public PageResponse<AuditLogSource> search(SearchCriteria criteria) {
        List<PageRow> rows = jdbc.query(
                sql.load(AuditSqlPaths.SEARCH),
                new MapSqlParameterSource()
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("action", criteria.action(), Types.VARCHAR)
                        .addValue("entityType", criteria.entityType(), Types.VARCHAR)
                        .addValue("entityCode", criteria.entityCode(), Types.VARCHAR)
                        .addValue("actorCode", criteria.actorCode(), Types.VARCHAR)
                        .addValue("from", criteria.from(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("to", criteria.to(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("size", criteria.size(), Types.INTEGER)
                        .addValue("offset", (long) criteria.pageIndex() * criteria.size(), Types.BIGINT),
                (rs, rowNum) -> new PageRow(
                        new AuditLogSource(
                                rs.getString("actor_type"),
                                rs.getString("actor_code"),
                                rs.getString("action"),
                                rs.getString("entity_type"),
                                rs.getString("entity_code"),
                                rs.getString("before_data"),
                                rs.getString("after_data"),
                                rs.getString("ip_address"),
                                Rows.dateTime(rs, "created_at")
                        ),
                        Rows.longValue(rs, "total_count")
                )
        );
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(PageRow::source).toList(),
                total,
                criteria.pageIndex(),
                criteria.size()
        );
    }

    private record PageRow(AuditLogSource source, long total) {
    }
}
