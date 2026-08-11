package com.gym.notification.application.port.in;

import com.gym.notification.application.query.GetNotificationQuery;
import com.gym.notification.application.query.SearchNotificationsQuery;
import com.gym.notification.application.view.NotificationDetail;
import com.gym.shared.api.PageResponse;

public interface QueryNotificationUseCase {
    NotificationDetail get(GetNotificationQuery query);

    PageResponse<NotificationDetail> search(SearchNotificationsQuery query);
}
