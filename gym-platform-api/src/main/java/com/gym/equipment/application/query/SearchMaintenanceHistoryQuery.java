package com.gym.equipment.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Validations;

public record SearchMaintenanceHistoryQuery(
        String branchCode,
        String assetCode,
        String ticketCode,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchMaintenanceHistoryQuery from(
            String branchCode,
            String assetCode,
            String ticketCode,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchMaintenanceHistoryQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(assetCode),
                QueryParams.filterOrNull(ticketCode),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
