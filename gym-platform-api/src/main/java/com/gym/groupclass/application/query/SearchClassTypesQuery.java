package com.gym.groupclass.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Validations;

public record SearchClassTypesQuery(
        String branchCode,
        String keyword,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchClassTypesQuery from(
            String branchCode,
            String keyword,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchClassTypesQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(keyword),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
