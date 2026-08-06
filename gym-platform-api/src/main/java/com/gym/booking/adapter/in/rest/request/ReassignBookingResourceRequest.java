package com.gym.booking.adapter.in.rest.request;

public record ReassignBookingResourceRequest(
        String reason,
        String resourceType,
        Long currentResourceId,
        Long replacementResourceId
) {
}
