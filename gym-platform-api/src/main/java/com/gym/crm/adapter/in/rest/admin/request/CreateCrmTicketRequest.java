package com.gym.crm.adapter.in.rest.admin.request;

public record CreateCrmTicketRequest(
        String branchCode,
        String memberCode,
        String category,
        String priority,
        String description
) {
}
