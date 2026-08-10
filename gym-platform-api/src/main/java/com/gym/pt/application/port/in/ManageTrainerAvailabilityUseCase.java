package com.gym.pt.application.port.in;

import com.gym.pt.application.command.ReplaceOwnTrainerAvailabilityCommand;
import com.gym.pt.application.command.ReplaceTrainerAvailabilityCommand;
import com.gym.pt.application.view.TrainerAvailabilityDetail;

public interface ManageTrainerAvailabilityUseCase {
    TrainerAvailabilityDetail replace(ReplaceTrainerAvailabilityCommand command);

    TrainerAvailabilityDetail replaceOwn(ReplaceOwnTrainerAvailabilityCommand command);
}
