package com.gym.equipment.adapter.out.persistence;

import com.gym.equipment.application.port.out.ReadEquipmentPort;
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
class EquipmentReadAdapter implements ReadEquipmentPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    EquipmentReadAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<EquipmentAssetSource> findAssetByCode(String assetCode) {
        return optional(
                EquipmentSqlPaths.FIND_ASSET,
                new MapSqlParameterSource("assetCode", assetCode),
                EquipmentRowMappers.ASSET
        );
    }

    @Override
    public PageResponse<EquipmentAssetSource> searchAssets(
            AssetSearchCriteria criteria
    ) {
        List<PageRow<EquipmentAssetSource>> rows = jdbc.query(
                sql.load(EquipmentSqlPaths.SEARCH_ASSETS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue("category", criteria.category(), Types.VARCHAR)
                        .addValue(
                                "status",
                                criteria.status() == null ? null : criteria.status().name(),
                                Types.VARCHAR
                        )
                        .addValue("roomId", criteria.roomId(), Types.BIGINT),
                pageMapper(EquipmentRowMappers.ASSET)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public Optional<MaintenanceTicketSource> findTicketByCode(String ticketCode) {
        return optional(
                EquipmentSqlPaths.FIND_TICKET,
                new MapSqlParameterSource("ticketCode", ticketCode),
                EquipmentRowMappers.TICKET
        );
    }

    @Override
    public PageResponse<MaintenanceTicketSource> searchTickets(
            TicketSearchCriteria criteria
    ) {
        List<PageRow<MaintenanceTicketSource>> rows = jdbc.query(
                sql.load(EquipmentSqlPaths.SEARCH_TICKETS),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("keyword", criteria.keyword(), Types.VARCHAR)
                        .addValue("assetCode", criteria.assetCode(), Types.VARCHAR)
                        .addValue(
                                "status",
                                criteria.status() == null ? null : criteria.status().name(),
                                Types.VARCHAR
                        )
                        .addValue(
                                "priority",
                                criteria.priority() == null ? null : criteria.priority().name(),
                                Types.VARCHAR
                        ),
                pageMapper(EquipmentRowMappers.TICKET)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    @Override
    public PageResponse<MaintenanceHistorySource> searchHistory(
            HistorySearchCriteria criteria
    ) {
        List<PageRow<MaintenanceHistorySource>> rows = jdbc.query(
                sql.load(EquipmentSqlPaths.SEARCH_HISTORY),
                pageParameters(criteria.pageIndex(), criteria.size())
                        .addValue("branchId", criteria.branchId(), Types.BIGINT)
                        .addValue("assetCode", criteria.assetCode(), Types.VARCHAR)
                        .addValue("ticketCode", criteria.ticketCode(), Types.VARCHAR),
                pageMapper(EquipmentRowMappers.HISTORY)
        );
        return page(rows, criteria.pageIndex(), criteria.size());
    }

    private <T> Optional<T> optional(
            String path,
            MapSqlParameterSource parameters,
            RowMapper<T> mapper
    ) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(
                    sql.load(path),
                    parameters,
                    mapper
            ));
        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    private static MapSqlParameterSource pageParameters(int pageIndex, int size) {
        return new MapSqlParameterSource()
                .addValue("size", size, Types.INTEGER)
                .addValue("offset", (long) pageIndex * size, Types.BIGINT);
    }

    private static <T> RowMapper<PageRow<T>> pageMapper(RowMapper<T> mapper) {
        return (rs, rowNum) -> new PageRow<>(
                mapper.mapRow(rs, rowNum),
                Rows.longValue(rs, "total_count")
        );
    }

    private static <T> PageResponse<T> page(
            List<PageRow<T>> rows,
            int pageIndex,
            int size
    ) {
        long total = rows.isEmpty() ? 0 : rows.getFirst().total();
        return PageResponse.ofPageIndex(
                rows.stream().map(PageRow::value).toList(),
                total,
                pageIndex,
                size
        );
    }

    private record PageRow<T>(T value, long total) {
    }
}
