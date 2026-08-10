package com.gym.privateroom.application.query;

import com.gym.privateroom.domain.PrivateRoomStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchPrivateRoomsQuery(
        String branchCode,
        String keyword,
        PrivateRoomStatus status,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchPrivateRoomsQuery from(
            String branchCode,
            String keyword,
            String status,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchPrivateRoomsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.searchOrEmpty(keyword),
                Enums.parseStrict(
                        PrivateRoomStatus.class,
                        "status",
                        QueryParams.filterOrNull(status)
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
