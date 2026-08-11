package com.gym.audit.adapter.out.persistence;

import com.gym.audit.api.AuditRecord;
import com.gym.audit.application.port.out.WriteAuditLogPort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Repository
class AuditLogWriteAdapter implements WriteAuditLogPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;
    private final ObjectMapper objectMapper;

    AuditLogWriteAdapter(
            NamedParameterJdbcTemplate jdbc,
            SqlLoader sql,
            ObjectMapper objectMapper
    ) {
        this.jdbc = jdbc;
        this.sql = sql;
        this.objectMapper = objectMapper;
    }

    @Override
    public void insert(AuditRecord record, String ipAddress) {
        int inserted = jdbc.update(
                sql.load(AuditSqlPaths.INSERT),
                new MapSqlParameterSource()
                        .addValue("actorType", record.actor().type().databaseValue())
                        .addValue("actorId", record.actor().id())
                        .addValue("actorCode", record.actor().code())
                        .addValue("action", record.action())
                        .addValue("entityType", record.entity().type())
                        .addValue("entityId", record.entity().id())
                        .addValue("entityCode", record.entity().code())
                        .addValue("branchId", record.entity().branchId())
                        .addValue("beforeData", serialize(record.beforeSnapshot()))
                        .addValue("afterData", serialize(record.afterSnapshot()))
                        .addValue("ipAddress", ipAddress)
        );
        if (inserted != 1) {
            throw new IllegalStateException("Audit log insert did not affect exactly one row");
        }
    }

    private String serialize(Object snapshot) {
        if (snapshot == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Audit snapshot could not be serialized", exception);
        }
    }
}
