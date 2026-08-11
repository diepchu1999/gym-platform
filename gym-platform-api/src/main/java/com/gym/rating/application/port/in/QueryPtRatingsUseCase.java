package com.gym.rating.application.port.in;

import com.gym.rating.application.query.SearchPtRatingsQuery;
import com.gym.rating.application.view.PtRatingListItem;
import com.gym.shared.api.PageResponse;

public interface QueryPtRatingsUseCase {
    PageResponse<PtRatingListItem> search(SearchPtRatingsQuery query);
}
