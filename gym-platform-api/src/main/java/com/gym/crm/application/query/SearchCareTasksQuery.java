package com.gym.crm.application.query;

import com.gym.crm.domain.CareTaskStatus;
import com.gym.crm.domain.CareTaskType;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchCareTasksQuery(
        String branchCode,
        String memberCode,
        String leadCode,
        CareTaskType taskType,
        CareTaskStatus status,
        String assignedEmployeeCode,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchCareTasksQuery from(
            String branchCode,
            String memberCode,
            String leadCode,
            String taskType,
            String status,
            String assignedEmployeeCode,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchCareTasksQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(memberCode),
                QueryParams.filterOrNull(leadCode),
                Enums.parseStrict(CareTaskType.class, "taskType", taskType),
                Enums.parseStrict(CareTaskStatus.class, "status", status),
                QueryParams.filterOrNull(assignedEmployeeCode),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
