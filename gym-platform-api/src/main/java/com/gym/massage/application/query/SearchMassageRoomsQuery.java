package com.gym.massage.application.query;

import com.gym.massage.domain.MassageRoomStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchMassageRoomsQuery(
        String branchCode,
        String keyword,
        MassageRoomStatus status,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchMassageRoomsQuery from(
            String branchCode,
            String keyword,
            String status,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchMassageRoomsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(
                        MassageRoomStatus.class,
                        "status",
                        QueryParams.filterOrNull(status)
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
