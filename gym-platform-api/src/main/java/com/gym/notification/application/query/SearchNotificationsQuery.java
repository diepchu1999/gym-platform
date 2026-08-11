package com.gym.notification.application.query;

import com.gym.notification.api.NotificationChannel;
import com.gym.notification.api.NotificationStatus;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record SearchNotificationsQuery(
        String branchCode,
        String memberCode,
        NotificationChannel channel,
        NotificationStatus status,
        OffsetDateTime scheduledFrom,
        OffsetDateTime scheduledTo,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    public static SearchNotificationsQuery from(
            String branchCode,
            String memberCode,
            String channel,
            String status,
            OffsetDateTime scheduledFrom,
            OffsetDateTime scheduledTo,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        if (scheduledFrom != null && scheduledTo != null
                && scheduledTo.isBefore(scheduledFrom)) {
            throw DomainException.validation("scheduledTo must be >= scheduledFrom");
        }
        PageParams pages = PageParams.normalize(page, size, 20, 100);
        return new SearchNotificationsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(memberCode),
                Enums.parseStrict(NotificationChannel.class, "channel", channel),
                Enums.parseStrict(NotificationStatus.class, "status", status),
                scheduledFrom,
                scheduledTo,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pages.page(),
                pages.size()
        );
    }
}
