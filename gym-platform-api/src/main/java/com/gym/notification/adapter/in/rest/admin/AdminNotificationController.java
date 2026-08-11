package com.gym.notification.adapter.in.rest.admin;

import com.gym.notification.adapter.in.rest.admin.response.NotificationResponse;
import com.gym.notification.application.port.in.QueryNotificationUseCase;
import com.gym.notification.application.query.GetNotificationQuery;
import com.gym.notification.application.query.SearchNotificationsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/v1/admin/notifications")
class AdminNotificationController {
    private final QueryNotificationUseCase queryNotifications;

    AdminNotificationController(QueryNotificationUseCase queryNotifications) {
        this.queryNotifications = queryNotifications;
    }

    @GetMapping("/{notificationCode}")
    ApiResponse<NotificationResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String notificationCode
    ) {
        return ApiResponse.success(
                "NOTIFICATION_FETCHED",
                "Notification fetched",
                NotificationResponse.fromDomain(queryNotifications.get(
                        GetNotificationQuery.from(notificationCode, jwt.getSubject())
                ))
        );
    }

    @GetMapping
    ApiResponse<PageResponse<NotificationResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String memberCode,
            @RequestParam(required = false) String channel,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) OffsetDateTime scheduledFrom,
            @RequestParam(required = false) OffsetDateTime scheduledTo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "NOTIFICATIONS_SEARCHED",
                "Notifications fetched",
                queryNotifications.search(SearchNotificationsQuery.from(
                        branchCode,
                        memberCode,
                        channel,
                        status,
                        scheduledFrom,
                        scheduledTo,
                        jwt.getSubject(),
                        page,
                        size
                )).map(NotificationResponse::fromDomain)
        );
    }
}
