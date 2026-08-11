package com.gym.rating.application.port.in;

import com.gym.rating.application.query.SearchPtRatingsQuery;
import com.gym.rating.application.view.PtRatingWithAuthorListItem;
import com.gym.shared.api.PageResponse;

public interface QueryPtRatingsWithAuthorsUseCase {
    PageResponse<PtRatingWithAuthorListItem> searchWithAuthors(SearchPtRatingsQuery query);
}
