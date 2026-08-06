package com.gym.booking.application.query;

import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.shared.api.QueryParams;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record BookingCalendarQuery(
        String branchCode,
        String memberCode,
        BookingType bookingType,
        BookingStatus status,
        OffsetDateTime fromTime,
        OffsetDateTime toTime,
        BookingResourceType resourceType,
        Long resourceId,
        String keycloakUserId
) {
    public static BookingCalendarQuery from(
            String branchCode,
            String memberCode,
            String bookingType,
            String status,
            String fromTime,
            String toTime,
            String resourceType,
            Long resourceId,
            String keycloakUserId
    ) {
        OffsetDateTime normalizedFrom = Validations.requireDateTime(fromTime, "fromTime");
        OffsetDateTime normalizedTo = Validations.requireDateTime(toTime, "toTime");
        SearchBookingsQuery.requireValidRange(normalizedFrom, normalizedTo);
        BookingResourceType normalizedResourceType = Enums.parseStrict(
                BookingResourceType.class,
                "resourceType",
                QueryParams.filterOrNull(resourceType)
        );
        SearchBookingsQuery.requireResourcePair(normalizedResourceType, resourceId);

        return new BookingCalendarQuery(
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
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
