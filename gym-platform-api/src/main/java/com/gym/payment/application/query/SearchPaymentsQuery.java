package com.gym.payment.application.query;

import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record SearchPaymentsQuery(
        String branchCode,
        PaymentStatus status,
        PaymentMethod paymentMethod,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public static SearchPaymentsQuery from(
            String branchCode,
            String status,
            String paymentMethod,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pageParams = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        return new SearchPaymentsQuery(
                Validations.requireText(branchCode, "branchCode"),
                Enums.parseStrict(PaymentStatus.class, "status", status),
                Enums.parseStrict(PaymentMethod.class, "paymentMethod", paymentMethod),
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pageParams.page(),
                pageParams.size()
        );
    }
}
