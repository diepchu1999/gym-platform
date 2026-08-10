package com.gym.booking.application.command;

import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingResource;
import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingType;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record CreateBookingCommand(
        String memberCode,
        String branchCode,
        BookingType bookingType,
        BookingPeriod period,
        List<BookingResource> resources,
        String keycloakUserId
) {
    public static CreateBookingCommand from(
            String memberCode,
            String branchCode,
            String bookingType,
            String startTime,
            String endTime,
            List<ResourceInput> resources,
            String keycloakUserId
    ) {
        BookingType normalizedType = Enums.requireStrict(
                BookingType.class,
                "bookingType",
                bookingType
        );
        if (!normalizedType.supportsOpaqueResourceBooking()) {
            throw DomainException.validation(
                    normalizedType + " must be booked through its owning module"
            );
        }

        List<BookingResource> normalizedResources = normalizeResources(resources);
        return new CreateBookingCommand(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(branchCode, "branchCode"),
                normalizedType,
                BookingPeriod.of(
                        Validations.requireDateTime(startTime, "startTime"),
                        Validations.requireDateTime(endTime, "endTime")
                ),
                normalizedResources,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }

    private static List<BookingResource> normalizeResources(List<ResourceInput> resources) {
        if (resources == null || resources.isEmpty()) {
            throw DomainException.validation("resources must contain at least one resource");
        }
        List<BookingResource> normalized = resources.stream()
                .map(CreateBookingCommand::normalizeResource)
                .toList();
        Set<BookingResource> distinct = new HashSet<>(normalized);
        if (distinct.size() != normalized.size()) {
            throw DomainException.validation("resources must not contain duplicates");
        }
        return List.copyOf(normalized);
    }

    private static BookingResource normalizeResource(ResourceInput resource) {
        if (resource == null) {
            throw DomainException.validation("resources must not contain null entries");
        }
        return BookingResource.of(
                Enums.requireStrict(
                        BookingResourceType.class,
                        "resourceType",
                        resource.resourceType()
                ),
                resource.resourceId()
        );
    }

    public record ResourceInput(String resourceType, Long resourceId) {
    }
}
