package com.gym.equipment.application.query;

import com.gym.equipment.domain.EquipmentStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchEquipmentAssetsQuery(
        String branchCode,
        String keyword,
        String category,
        EquipmentStatus status,
        String roomCode,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchEquipmentAssetsQuery from(
            String branchCode,
            String keyword,
            String category,
            String status,
            String roomCode,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchEquipmentAssetsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                QueryParams.filterOrNull(category),
                Enums.parseStrict(EquipmentStatus.class, "status", status),
                QueryParams.filterOrNull(roomCode),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
