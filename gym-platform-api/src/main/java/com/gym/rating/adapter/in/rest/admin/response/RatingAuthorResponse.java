package com.gym.rating.adapter.in.rest.admin.response;

import com.gym.rating.application.view.RatingAuthorView;

public record RatingAuthorResponse(
        String memberCode,
        String fullName
) {
    public static RatingAuthorResponse fromDomain(RatingAuthorView source) {
        return new RatingAuthorResponse(source.memberCode(), source.fullName());
    }
}
