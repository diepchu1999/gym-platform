package com.gym.messaging.adapter.out.persistence;

import com.gym.messaging.application.port.out.WriteOutboxEventPort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Repository
class OutboxEventWriteAdapter implements WriteOutboxEventPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;
    private final ObjectMapper objectMapper;

    OutboxEventWriteAdapter(
            NamedParameterJdbcTemplate jdbc,
            SqlLoader sql,
            ObjectMapper objectMapper
    ) {
        this.jdbc = jdbc;
        this.sql = sql;
        this.objectMapper = objectMapper;
    }

    @Override
    public void insert(NewOutboxEvent event) {
        int inserted = jdbc.update(
                sql.load(OutboxEventSqlPaths.INSERT),
                new MapSqlParameterSource()
                        .addValue("aggregateType", event.aggregateType())
                        .addValue("aggregateId", event.aggregateId())
                        .addValue("eventType", event.eventType())
                        .addValue("payload", serialize(event))
        );
        if (inserted != 1) {
            throw new IllegalStateException("Outbox event insert did not affect exactly one row");
        }
    }

    private String serialize(NewOutboxEvent event) {
        try {
            return objectMapper.writeValueAsString(event.payload());
        } catch (JacksonException exception) {
            throw new IllegalStateException("Outbox payload could not be serialized", exception);
        }
    }
}
