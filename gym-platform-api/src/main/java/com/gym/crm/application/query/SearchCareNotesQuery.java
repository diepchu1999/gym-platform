package com.gym.crm.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Validations;

public record SearchCareNotesQuery(
        String branchCode,
        String memberCode,
        String noteType,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchCareNotesQuery from(
            String branchCode,
            String memberCode,
            String noteType,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchCareNotesQuery(
                Validations.requireText(branchCode, "branchCode"),
                Validations.requireText(memberCode, "memberCode"),
                QueryParams.filterOrNull(noteType),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
