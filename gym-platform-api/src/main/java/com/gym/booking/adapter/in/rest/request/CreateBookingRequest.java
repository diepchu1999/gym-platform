package com.gym.booking.adapter.in.rest.request;

import java.util.List;

public record CreateBookingRequest(
        String memberCode,
        String branchCode,
        String bookingType,
        String startTime,
        String endTime,
        List<ResourceRequest> resources
) {
    public record ResourceRequest(String resourceType, Long resourceId) {
    }
}
