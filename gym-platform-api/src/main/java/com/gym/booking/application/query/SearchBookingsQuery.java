package com.gym.booking.application.query;

import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.shared.api.PageParams;
import com.gym.shared.api.Paged;
import com.gym.shared.api.QueryParams;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record SearchBookingsQuery(
        String branchCode,
        String memberCode,
        BookingType bookingType,
        BookingStatus status,
        OffsetDateTime fromTime,
        OffsetDateTime toTime,
        BookingResourceType resourceType,
        Long resourceId,
        String keycloakUserId,
        int page,
        int size
) implements Paged {
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public static SearchBookingsQuery from(
            String branchCode,
            String memberCode,
            String bookingType,
            String status,
            String fromTime,
            String toTime,
            String resourceType,
            Long resourceId,
            String keycloakUserId,
            Integer page,
            Integer size
    ) {
        PageParams pageParams = PageParams.normalize(page, size, DEFAULT_SIZE, MAX_SIZE);
        OffsetDateTime normalizedFrom = optionalDateTime(fromTime, "fromTime");
        OffsetDateTime normalizedTo = optionalDateTime(toTime, "toTime");
        requireValidRange(normalizedFrom, normalizedTo);
        BookingResourceType normalizedResourceType = Enums.parseStrict(
                BookingResourceType.class,
                "resourceType",
                QueryParams.filterOrNull(resourceType)
        );
        requireResourcePair(normalizedResourceType, resourceId);
        return new SearchBookingsQuery(
                Validations.requireText(branchCode, "branchCode"),
                QueryParams.filterOrNull(memberCode),
                Enums.parseStrict(
                        BookingType.class,
                        "bookingType",
                        QueryParams.filterOrNull(bookingType)
                ),
                Enums.parseStrict(
                        BookingStatus.class,
                        "status",
                        QueryParams.filterOrNull(status)
                ),
                normalizedFrom,
                normalizedTo,
                normalizedResourceType,
                resourceId,
                Validations.requireText(keycloakUserId, "keycloakUserId"),
                pageParams.page(),
                pageParams.size()
        );
    }

    static OffsetDateTime optionalDateTime(String value, String field) {
        String normalized = QueryParams.filterOrNull(value);
        return normalized == null ? null : Validations.requireDateTime(normalized, field);
    }

    static void requireValidRange(OffsetDateTime fromTime, OffsetDateTime toTime) {
        if (fromTime != null && toTime != null && !toTime.isAfter(fromTime)) {
            throw DomainException.validation("toTime must be after fromTime");
        }
    }

    static void requireResourcePair(BookingResourceType resourceType, Long resourceId) {
        if ((resourceType == null) != (resourceId == null)) {
            throw DomainException.validation(
                    "resourceType and resourceId must be provided together"
            );
        }
        if (resourceId != null && resourceId <= 0) {
            throw DomainException.validation("resourceId must be > 0");
        }
    }
}
