package com.gym.payment.application.query;

import com.gym.payment.domain.OrderStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchOrdersQuery(
        String branchCode,
        String memberCode,
        OrderStatus status,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public static SearchOrdersQuery from(
            String branchCode,
            String memberCode,
            String status,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pageParams = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        return new SearchOrdersQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(memberCode),
                Enums.parseStrict(
                        OrderStatus.class,
                        "status",
                        QueryParams.filterOrNull(status)
                ),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pageParams.page(),
                pageParams.size()
        );
    }
}
