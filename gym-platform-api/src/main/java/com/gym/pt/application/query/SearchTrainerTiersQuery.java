package com.gym.pt.application.query;

import com.gym.pt.domain.TrainerTierStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchTrainerTiersQuery(
        String keyword,
        TrainerTierStatus status,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchTrainerTiersQuery from(
            String keyword,
            String status,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchTrainerTiersQuery(
                QueryParams.filterOrNull(keyword),
                Enums.parseStrict(TrainerTierStatus.class, "status", status),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
