package com.gym.crm.adapter.out.persistence;

import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.shared.api.PageResponse;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
class CrmReadAdapter implements ReadCrmPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CrmReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<LeadSource> findLeadByCode(String code) {
        return optional(CrmSqlPaths.FIND_LEAD, code, CrmRowMappers.LEAD);
    }

    @Override
    public PageResponse<LeadSource> searchLeads(LeadSearchCriteria criteria) {
        List<PageRow<LeadSource>> rows = jdbc.query(
                sql.load(CrmSqlPaths.SEARCH_LEADS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue("status", name(criteria.status()), Types.VARCHAR)
                        .addValue("assignedTo", criteria.assignedStaffId(), Types.BIGINT),
                pageMapper(CrmRowMappers.LEAD)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<CareTaskSource> findCareTaskByCode(String code) {
        return optional(CrmSqlPaths.FIND_CARE_TASK, code, CrmRowMappers.CARE_TASK);
    }

    @Override
    public PageResponse<CareTaskSource> searchCareTasks(CareTaskSearchCriteria criteria) {
        List<PageRow<CareTaskSource>> rows = jdbc.query(
                sql.load(CrmSqlPaths.SEARCH_CARE_TASKS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("memberId", criteria.memberId(), Types.BIGINT)
                        .addValue("leadId", criteria.leadId(), Types.BIGINT)
                        .addValue("taskType", name(criteria.taskType()), Types.VARCHAR)
                        .addValue("status", name(criteria.status()), Types.VARCHAR)
                        .addValue("assignedTo", criteria.assignedStaffId(), Types.BIGINT),
                pageMapper(CrmRowMappers.CARE_TASK)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<CareNoteSource> findCareNoteByCode(String code) {
        return optional(CrmSqlPaths.FIND_CARE_NOTE, code, CrmRowMappers.CARE_NOTE);
    }

    @Override
    public PageResponse<CareNoteSource> searchCareNotes(CareNoteSearchCriteria criteria) {
        List<PageRow<CareNoteSource>> rows = jdbc.query(
                sql.load(CrmSqlPaths.SEARCH_CARE_NOTES),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("memberId", criteria.memberId(), Types.BIGINT)
                        .addValue("noteType", criteria.noteType(), Types.VARCHAR),
                pageMapper(CrmRowMappers.CARE_NOTE)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<TicketSource> findTicketByCode(String code) {
        return optional(CrmSqlPaths.FIND_TICKET, code, CrmRowMappers.TICKET);
    }

    @Override
    public PageResponse<TicketSource> searchTickets(TicketSearchCriteria criteria) {
        List<PageRow<TicketSource>> rows = jdbc.query(
                sql.load(CrmSqlPaths.SEARCH_TICKETS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue("status", name(criteria.status()), Types.VARCHAR)
                        .addValue("priority", name(criteria.priority()), Types.VARCHAR)
                        .addValue("assignedTo", criteria.assignedStaffId(), Types.BIGINT),
                pageMapper(CrmRowMappers.TICKET)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    private <T> Optional<T> optional(String path, String code, RowMapper<T> mapper) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path), new MapSqlParameterSource("code", code), mapper
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private static MapSqlParameterSource pageParameters(int pageIndex, int size) {
        return new MapSqlParameterSource()
                .addValue("limit", size, Types.INTEGER)
                .addValue("offset", (long) pageIndex * size, Types.BIGINT);
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static <T> RowMapper<PageRow<T>> pageMapper(RowMapper<T> mapper) {
        return (rs, rowNum) -> new PageRow<>(
                mapper.mapRow(rs, rowNum), Rows.longValue(rs, "total_count")
        );
    }

    private static <T> PageResponse<T> page(List<PageRow<T>> rows, int pageIndex, int size) {
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(PageRow::value).toList(), total, pageIndex, size
        );
    }

    private record PageRow<T>(T value, long total) {
    }
}
