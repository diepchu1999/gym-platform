package com.gym.booking.application.command;

import com.gym.booking.domain.BookingInterruptionReason;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingResourceType;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record ReassignBookingResourceCommand(
        String bookingCode,
        BookingInterruptionReason reason,
        BookingResource currentResource,
        BookingResource replacementResource,
        String keycloakUserId
) {
    public static ReassignBookingResourceCommand from(
            String bookingCode,
            String reason,
            String resourceType,
            Long currentResourceId,
            Long replacementResourceId,
            String keycloakUserId
    ) {
        BookingResourceType normalizedType = Enums.requireStrict(
                BookingResourceType.class,
                "resourceType",
                resourceType
        );
        BookingResource current = BookingResource.of(normalizedType, currentResourceId);
        BookingResource replacement = BookingResource.of(normalizedType, replacementResourceId);
        if (current.equals(replacement)) {
            throw DomainException.validation(
                    "replacementResourceId must differ from currentResourceId"
            );
        }
        return new ReassignBookingResourceCommand(
                Validations.requireText(bookingCode, "bookingCode"),
                Enums.requireStrict(
                        BookingInterruptionReason.class,
                        "reason",
                        reason
                ),
                current,
                replacement,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
