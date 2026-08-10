package com.gym.equipment.application.query;

import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceTicketStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchMaintenanceTicketsQuery(
        String branchCode,
        String keyword,
        String assetCode,
        MaintenanceTicketStatus status,
        MaintenancePriority priority,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchMaintenanceTicketsQuery from(
            String branchCode,
            String keyword,
            String assetCode,
            String status,
            String priority,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchMaintenanceTicketsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                QueryParams.filterOrNull(assetCode),
                Enums.parseStrict(MaintenanceTicketStatus.class, "status", status),
                Enums.parseStrict(MaintenancePriority.class, "priority", priority),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
