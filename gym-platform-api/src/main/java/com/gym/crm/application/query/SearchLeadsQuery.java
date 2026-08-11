package com.gym.crm.application.query;

import com.gym.crm.domain.LeadStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchLeadsQuery(
        String branchCode,
        String keyword,
        LeadStatus status,
        String assignedEmployeeCode,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchLeadsQuery from(
            String branchCode,
            String keyword,
            String status,
            String assignedEmployeeCode,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchLeadsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(LeadStatus.class, "status", status),
                QueryParams.filterOrNull(assignedEmployeeCode),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
