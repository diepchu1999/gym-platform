package com.gym.crm.adapter.out.persistence;

import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.domain.CareTaskStatus;
import com.gym.crm.domain.CareTaskType;
import com.gym.crm.domain.CrmTicketPriority;
import com.gym.crm.domain.CrmTicketStatus;
import com.gym.crm.domain.LeadStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class CrmRowMappers {
    static final RowMapper<ReadCrmPort.LeadSource> LEAD = (rs, rowNum) ->
            new ReadCrmPort.LeadSource(
                    Rows.longValue(rs, "id"), Rows.string(rs, "code"),
                    Rows.longValue(rs, "branch_id"), Rows.string(rs, "full_name"),
                    Rows.string(rs, "phone"), Rows.string(rs, "email"),
                    Rows.string(rs, "source"), Rows.string(rs, "interested_service"),
                    LeadStatus.valueOf(Rows.string(rs, "status")),
                    Rows.longOrNull(rs, "assigned_to"), Rows.dateTime(rs, "next_follow_up_at"),
                    Rows.longOrNull(rs, "converted_member_id"), Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadCrmPort.CareTaskSource> CARE_TASK = (rs, rowNum) ->
            new ReadCrmPort.CareTaskSource(
                    Rows.longValue(rs, "id"), Rows.string(rs, "task_code"),
                    Rows.longValue(rs, "branch_id"), Rows.longOrNull(rs, "member_id"),
                    Rows.longOrNull(rs, "lead_id"), Rows.string(rs, "lead_code"),
                    CareTaskType.valueOf(Rows.string(rs, "task_type")),
                    Rows.longOrNull(rs, "assigned_to"),
                    Rows.string(rs, "related_booking_code"), Rows.dateTime(rs, "due_at"),
                    CareTaskStatus.valueOf(Rows.string(rs, "status")),
                    Rows.string(rs, "result"), Rows.string(rs, "note"),
                    Rows.dateTime(rs, "created_at"), Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadCrmPort.CareNoteSource> CARE_NOTE = (rs, rowNum) ->
            new ReadCrmPort.CareNoteSource(
                    Rows.longValue(rs, "id"), Rows.string(rs, "note_code"),
                    Rows.longValue(rs, "branch_id"), Rows.longValue(rs, "member_id"),
                    Rows.longValue(rs, "author_staff_id"), Rows.string(rs, "note_type"),
                    Rows.string(rs, "note"), Rows.dateTime(rs, "created_at")
            );

    static final RowMapper<ReadCrmPort.TicketSource> TICKET = (rs, rowNum) ->
            new ReadCrmPort.TicketSource(
                    Rows.longValue(rs, "id"), Rows.string(rs, "ticket_code"),
                    Rows.longOrNull(rs, "member_id"), Rows.longValue(rs, "branch_id"),
                    Rows.string(rs, "category"),
                    CrmTicketPriority.valueOf(Rows.string(rs, "priority")),
                    CrmTicketStatus.valueOf(Rows.string(rs, "status")),
                    Rows.longOrNull(rs, "assigned_to"), Rows.string(rs, "description"),
                    Rows.string(rs, "resolution"), Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    private CrmRowMappers() {
    }
}
