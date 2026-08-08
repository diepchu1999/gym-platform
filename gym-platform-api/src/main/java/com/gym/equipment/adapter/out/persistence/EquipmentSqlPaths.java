package com.gym.equipment.adapter.out.persistence;

final class EquipmentSqlPaths {
    static final String FIND_ASSET = "sql/equipment/find_asset_by_code.sql";
    static final String SEARCH_ASSETS = "sql/equipment/search_assets.sql";
    static final String FIND_TICKET = "sql/equipment/find_ticket_by_code.sql";
    static final String SEARCH_TICKETS = "sql/equipment/search_tickets.sql";
    static final String SEARCH_HISTORY = "sql/equipment/search_history.sql";
    static final String INSERT_ASSET = "sql/equipment/insert_asset.sql";
    static final String UPDATE_ASSET = "sql/equipment/update_asset.sql";
    static final String CHANGE_ASSET_STATUS = "sql/equipment/change_asset_status.sql";
    static final String MARK_ASSET_BROKEN = "sql/equipment/mark_asset_broken.sql";
    static final String MARK_ASSET_UNDER_MAINTENANCE =
            "sql/equipment/mark_asset_under_maintenance.sql";
    static final String MARK_ASSET_RESOLVED = "sql/equipment/mark_asset_resolved.sql";
    static final String INSERT_TICKET = "sql/equipment/insert_ticket.sql";
    static final String ASSIGN_TICKET = "sql/equipment/assign_ticket.sql";
    static final String START_TICKET = "sql/equipment/start_ticket.sql";
    static final String WAIT_FOR_CUSTOMER = "sql/equipment/wait_for_customer.sql";
    static final String RESOLVE_TICKET = "sql/equipment/resolve_ticket.sql";
    static final String CLOSE_TICKET = "sql/equipment/close_ticket.sql";
    static final String INSERT_HISTORY = "sql/equipment/insert_history.sql";

    private EquipmentSqlPaths() {
    }
}
