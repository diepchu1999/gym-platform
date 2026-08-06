package com.gym.booking.domain;

import com.gym.shared.error.DomainException;

public record BookingResource(BookingResourceType type, long id) {
    public static BookingResource of(BookingResourceType type, Long id) {
        if (type == null) {
            throw DomainException.validation("resourceType is required");
        }
        if (id == null || id <= 0) {
            throw DomainException.validation("resourceId must be > 0");
        }
        return new BookingResource(type, id);
    }
}
