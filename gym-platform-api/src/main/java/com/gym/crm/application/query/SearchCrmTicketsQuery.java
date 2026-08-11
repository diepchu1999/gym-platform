package com.gym.crm.application.query;

import com.gym.crm.domain.CrmTicketPriority;
import com.gym.crm.domain.CrmTicketStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchCrmTicketsQuery(
        String branchCode,
        String keyword,
        CrmTicketStatus status,
        CrmTicketPriority priority,
        String assignedEmployeeCode,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchCrmTicketsQuery from(
            String branchCode,
            String keyword,
            String status,
            String priority,
            String assignedEmployeeCode,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchCrmTicketsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(CrmTicketStatus.class, "status", status),
                Enums.parseStrict(CrmTicketPriority.class, "priority", priority),
                QueryParams.filterOrNull(assignedEmployeeCode),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
