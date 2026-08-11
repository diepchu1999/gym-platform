package com.gym.crm.adapter.out.persistence;

import com.gym.crm.application.port.out.WriteCrmPort;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
class CrmWriteAdapter implements WriteCrmPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CrmWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedResource createLead(NewLead lead) {
        return insert(
                CrmSqlPaths.INSERT_LEAD,
                new MapSqlParameterSource()
                        .addValue("branchId", lead.branchId(), Types.BIGINT)
                        .addValue("fullName", lead.fullName(), Types.VARCHAR)
                        .addValue("phone", lead.phone(), Types.VARCHAR)
                        .addValue("email", lead.email(), Types.VARCHAR)
                        .addValue("source", lead.source(), Types.VARCHAR)
                        .addValue("interestedService", lead.interestedService(), Types.VARCHAR)
                        .addValue("assignedTo", lead.assignedTo(), Types.BIGINT)
                        .addValue("nextFollowUpAt", lead.nextFollowUpAt(), Types.TIMESTAMP_WITH_TIMEZONE),
                "CRM lead"
        );
    }

    @Override
    public int markLeadContacted(String code) {
        return action(CrmSqlPaths.MARK_LEAD_CONTACTED, code);
    }

    @Override
    public int markLeadInterested(String code) {
        return action(CrmSqlPaths.MARK_LEAD_INTERESTED, code);
    }

    @Override
    public int markLeadVisited(String code) {
        return action(CrmSqlPaths.MARK_LEAD_VISITED, code);
    }

    @Override
    public int markLeadTrialRegistered(String code) {
        return action(CrmSqlPaths.MARK_LEAD_TRIAL_REGISTERED, code);
    }

    @Override
    public int convertLead(String code, long memberId) {
        return jdbc.update(
                sql.load(CrmSqlPaths.CONVERT_LEAD),
                new MapSqlParameterSource("code", code)
                        .addValue("memberId", memberId, Types.BIGINT)
        );
    }

    @Override
    public int markLeadLost(String code) {
        return action(CrmSqlPaths.MARK_LEAD_LOST, code);
    }

    @Override
    public InsertedResource createCareTask(NewCareTask task) {
        return insert(
                CrmSqlPaths.INSERT_CARE_TASK,
                new MapSqlParameterSource()
                        .addValue("branchId", task.branchId(), Types.BIGINT)
                        .addValue("memberId", task.memberId(), Types.BIGINT)
                        .addValue("leadId", task.leadId(), Types.BIGINT)
                        .addValue("taskType", task.taskType().name(), Types.VARCHAR)
                        .addValue("assignedTo", task.assignedTo(), Types.BIGINT)
                        .addValue("dueAt", task.dueAt(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("note", task.note(), Types.VARCHAR),
                "CRM care task"
        );
    }

    @Override
    public Optional<InsertedResource> createNoShowCareTask(NewNoShowCareTask task) {
        List<InsertedResource> inserted = jdbc.query(
                sql.load(CrmSqlPaths.INSERT_NO_SHOW_CARE_TASK),
                new MapSqlParameterSource()
                        .addValue("branchId", task.branchId(), Types.BIGINT)
                        .addValue("memberId", task.memberId(), Types.BIGINT)
                        .addValue("bookingId", task.bookingId(), Types.BIGINT)
                        .addValue("bookingCode", task.bookingCode(), Types.VARCHAR)
                        .addValue("sourceEventId", task.sourceEventId(), Types.OTHER)
                        .addValue("dueAt", task.dueAt(), Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new InsertedResource(
                        Rows.longValue(rs, "id"), Rows.string(rs, "code")
                )
        );
        return inserted.stream().findFirst();
    }

    @Override
    public int startCareTask(String code) {
        return action(CrmSqlPaths.START_CARE_TASK, code);
    }

    @Override
    public int completeCareTask(String code, String result) {
        return jdbc.update(
                sql.load(CrmSqlPaths.COMPLETE_CARE_TASK),
                new MapSqlParameterSource("code", code).addValue("result", result, Types.VARCHAR)
        );
    }

    @Override
    public int cancelCareTask(String code) {
        return action(CrmSqlPaths.CANCEL_CARE_TASK, code);
    }

    @Override
    public InsertedResource addCareNote(NewCareNote note) {
        return insert(
                CrmSqlPaths.INSERT_CARE_NOTE,
                new MapSqlParameterSource()
                        .addValue("branchId", note.branchId(), Types.BIGINT)
                        .addValue("memberId", note.memberId(), Types.BIGINT)
                        .addValue("authorStaffId", note.authorStaffId(), Types.BIGINT)
                        .addValue("noteType", note.noteType(), Types.VARCHAR)
                        .addValue("note", note.note(), Types.VARCHAR),
                "CRM care note"
        );
    }

    @Override
    public InsertedResource createTicket(NewTicket ticket) {
        return insert(
                CrmSqlPaths.INSERT_TICKET,
                new MapSqlParameterSource()
                        .addValue("memberId", ticket.memberId(), Types.BIGINT)
                        .addValue("branchId", ticket.branchId(), Types.BIGINT)
                        .addValue("category", ticket.category(), Types.VARCHAR)
                        .addValue("priority", ticket.priority().name(), Types.VARCHAR)
                        .addValue("description", ticket.description(), Types.VARCHAR),
                "CRM ticket"
        );
    }

    @Override
    public int assignTicket(String code, long assigneeStaffId) {
        return jdbc.update(
                sql.load(CrmSqlPaths.ASSIGN_TICKET),
                new MapSqlParameterSource("code", code)
                        .addValue("assigneeStaffId", assigneeStaffId, Types.BIGINT)
        );
    }

    @Override
    public int startTicket(String code) {
        return action(CrmSqlPaths.START_TICKET, code);
    }

    @Override
    public int waitForCustomer(String code) {
        return action(CrmSqlPaths.WAIT_FOR_CUSTOMER, code);
    }

    @Override
    public int resumeTicket(String code) {
        return action(CrmSqlPaths.RESUME_TICKET, code);
    }

    @Override
    public int resolveTicket(String code, String resolution) {
        return jdbc.update(
                sql.load(CrmSqlPaths.RESOLVE_TICKET),
                new MapSqlParameterSource("code", code)
                        .addValue("resolution", resolution, Types.VARCHAR)
        );
    }

    @Override
    public int closeTicket(String code) {
        return action(CrmSqlPaths.CLOSE_TICKET, code);
    }

    private int action(String path, String code) {
        return jdbc.update(sql.load(path), new MapSqlParameterSource("code", code));
    }

    private InsertedResource insert(
            String path,
            MapSqlParameterSource parameters,
            String resourceName
    ) {
        InsertedResource inserted = jdbc.queryForObject(
                sql.load(path),
                parameters,
                (rs, rowNum) -> new InsertedResource(
                        Rows.longValue(rs, "id"), Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException(resourceName + " insert returned no row");
        }
        return inserted;
    }
}
