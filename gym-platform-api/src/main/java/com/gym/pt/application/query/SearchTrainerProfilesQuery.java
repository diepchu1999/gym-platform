package com.gym.pt.application.query;

import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchTrainerProfilesQuery(
        String branchCode,
        String keyword,
        TrainerProfileStatus status,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchTrainerProfilesQuery from(
            String branchCode,
            String keyword,
            String status,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchTrainerProfilesQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(
                        TrainerProfileStatus.class,
                        "status",
                        QueryParams.filterOrNull(status)
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
