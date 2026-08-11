package com.gym.rating.adapter.in.rest.admin;

import com.gym.rating.adapter.in.rest.admin.response.PtRatingResponse;
import com.gym.rating.adapter.in.rest.admin.response.PtRatingWithAuthorResponse;
import com.gym.rating.application.port.in.QueryPtRatingsUseCase;
import com.gym.rating.application.port.in.QueryPtRatingsWithAuthorsUseCase;
import com.gym.rating.application.query.SearchPtRatingsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;

@RestController
@RequestMapping("/api/v1/admin/ratings/pt")
class AdminRatingController {
    private final QueryPtRatingsUseCase queryRatings;
    private final QueryPtRatingsWithAuthorsUseCase queryRatingsWithAuthors;

    AdminRatingController(
            QueryPtRatingsUseCase queryRatings,
            QueryPtRatingsWithAuthorsUseCase queryRatingsWithAuthors
    ) {
        this.queryRatings = queryRatings;
        this.queryRatingsWithAuthors = queryRatingsWithAuthors;
    }

    @GetMapping
    ApiResponse<PageResponse<PtRatingResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String trainerCode,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        SearchPtRatingsQuery query = query(
                jwt, branchCode, trainerCode, rating, from, to, page, size
        );
        return ApiResponse.success(
                "PT_RATINGS_SEARCHED",
                "PT ratings fetched without author identity",
                queryRatings.search(query).map(PtRatingResponse::fromDomain)
        );
    }

    @GetMapping("/with-authors")
    ApiResponse<PageResponse<PtRatingWithAuthorResponse>> searchWithAuthors(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String trainerCode,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        SearchPtRatingsQuery query = query(
                jwt, branchCode, trainerCode, rating, from, to, page, size
        );
        return ApiResponse.success(
                "PT_RATINGS_WITH_AUTHORS_SEARCHED",
                "PT ratings fetched with author identity",
                queryRatingsWithAuthors.searchWithAuthors(query)
                        .map(PtRatingWithAuthorResponse::fromDomain)
        );
    }

    private static SearchPtRatingsQuery query(
            Jwt jwt,
            String branchCode,
            String trainerCode,
            Integer rating,
            OffsetDateTime from,
            OffsetDateTime to,
            Integer page,
            Integer size
    ) {
        return SearchPtRatingsQuery.from(
                branchCode,
                trainerCode,
                rating,
                from,
                to,
                jwt.getSubject(),
                page,
                size
        );
    }
}
