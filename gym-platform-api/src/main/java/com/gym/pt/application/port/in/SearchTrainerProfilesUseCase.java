package com.gym.pt.application.port.in;

import com.gym.pt.application.query.SearchTrainerProfilesQuery;
import com.gym.pt.application.view.TrainerProfileDetail;
import com.gym.shared.api.PageResponse;

@FunctionalInterface
public interface SearchTrainerProfilesUseCase {
    PageResponse<TrainerProfileDetail> handle(SearchTrainerProfilesQuery query);
}
