package com.gym.crm.adapter.out.persistence;

final class CrmSqlPaths {
    static final String INSERT_LEAD = "sql/crm/insert_lead.sql";
    static final String FIND_LEAD = "sql/crm/find_lead_by_code.sql";
    static final String SEARCH_LEADS = "sql/crm/search_leads.sql";
    static final String MARK_LEAD_CONTACTED = "sql/crm/mark_lead_contacted.sql";
    static final String MARK_LEAD_INTERESTED = "sql/crm/mark_lead_interested.sql";
    static final String MARK_LEAD_VISITED = "sql/crm/mark_lead_visited.sql";
    static final String MARK_LEAD_TRIAL_REGISTERED = "sql/crm/mark_lead_trial_registered.sql";
    static final String CONVERT_LEAD = "sql/crm/convert_lead.sql";
    static final String MARK_LEAD_LOST = "sql/crm/mark_lead_lost.sql";
    static final String INSERT_CARE_TASK = "sql/crm/insert_care_task.sql";
    static final String INSERT_NO_SHOW_CARE_TASK = "sql/crm/insert_no_show_care_task.sql";
    static final String FIND_CARE_TASK = "sql/crm/find_care_task_by_code.sql";
    static final String SEARCH_CARE_TASKS = "sql/crm/search_care_tasks.sql";
    static final String START_CARE_TASK = "sql/crm/start_care_task.sql";
    static final String COMPLETE_CARE_TASK = "sql/crm/complete_care_task.sql";
    static final String CANCEL_CARE_TASK = "sql/crm/cancel_care_task.sql";
    static final String INSERT_CARE_NOTE = "sql/crm/insert_care_note.sql";
    static final String FIND_CARE_NOTE = "sql/crm/find_care_note_by_code.sql";
    static final String SEARCH_CARE_NOTES = "sql/crm/search_care_notes.sql";
    static final String INSERT_TICKET = "sql/crm/insert_ticket.sql";
    static final String FIND_TICKET = "sql/crm/find_ticket_by_code.sql";
    static final String SEARCH_TICKETS = "sql/crm/search_tickets.sql";
    static final String ASSIGN_TICKET = "sql/crm/assign_ticket.sql";
    static final String START_TICKET = "sql/crm/start_ticket.sql";
    static final String WAIT_FOR_CUSTOMER = "sql/crm/wait_for_customer.sql";
    static final String RESUME_TICKET = "sql/crm/resume_ticket.sql";
    static final String RESOLVE_TICKET = "sql/crm/resolve_ticket.sql";
    static final String CLOSE_TICKET = "sql/crm/close_ticket.sql";

    private CrmSqlPaths() {
    }
}
