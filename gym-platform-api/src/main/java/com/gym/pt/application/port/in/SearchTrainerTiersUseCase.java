package com.gym.pt.application.port.in;

import com.gym.pt.application.query.SearchTrainerTiersQuery;
import com.gym.pt.application.view.TrainerTierDetail;
import com.gym.shared.api.PageResponse;

public interface SearchTrainerTiersUseCase {
    PageResponse<TrainerTierDetail> handle(SearchTrainerTiersQuery query);
}
