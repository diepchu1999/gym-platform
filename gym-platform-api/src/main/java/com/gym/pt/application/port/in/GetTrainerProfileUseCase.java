package com.gym.pt.application.port.in;

import com.gym.pt.application.query.GetTrainerProfileQuery;
import com.gym.pt.application.view.TrainerProfileDetail;

public interface GetTrainerProfileUseCase {
    TrainerProfileDetail get(GetTrainerProfileQuery query);

    TrainerProfileDetail getOwn(String keycloakUserId);
}
