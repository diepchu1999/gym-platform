package com.gym.massage.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Validations;

public record SearchMassageServicesQuery(
        String branchCode,
        String keyword,
        Boolean active,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchMassageServicesQuery from(
            String branchCode,
            String keyword,
            Boolean active,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchMassageServicesQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                active,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
