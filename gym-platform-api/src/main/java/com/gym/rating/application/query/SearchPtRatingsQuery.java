package com.gym.rating.application.query;

import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record SearchPtRatingsQuery(
        String branchCode,
        String trainerCode,
        Integer rating,
        OffsetDateTime from,
        OffsetDateTime to,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public SearchPtRatingsQuery {
        if (rating != null && (rating < 1 || rating > 5)) {
            throw DomainException.validation("rating must be between 1 and 5");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw DomainException.validation("from must not be after to");
        }
    }

    public static SearchPtRatingsQuery from(
            String branchCode,
            String trainerCode,
            Integer rating,
            OffsetDateTime from,
            OffsetDateTime to,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchPtRatingsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(trainerCode),
                rating,
                from,
                to,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
