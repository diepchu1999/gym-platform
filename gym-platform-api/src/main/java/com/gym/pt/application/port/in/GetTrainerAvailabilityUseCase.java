package com.gym.pt.application.port.in;

import com.gym.pt.application.query.GetTrainerAvailabilityQuery;
import com.gym.pt.application.view.TrainerAvailabilityDetail;

public interface GetTrainerAvailabilityUseCase {
    TrainerAvailabilityDetail get(GetTrainerAvailabilityQuery query);

    TrainerAvailabilityDetail getOwn(String keycloakUserId);
}
