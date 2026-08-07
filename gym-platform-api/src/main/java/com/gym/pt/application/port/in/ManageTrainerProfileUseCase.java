package com.gym.pt.application.port.in;

import com.gym.pt.application.command.CreateTrainerProfileCommand;
import com.gym.pt.application.command.UpdateTrainerProfileCommand;
import com.gym.pt.application.view.TrainerProfileDetail;

public interface ManageTrainerProfileUseCase {
    TrainerProfileDetail create(CreateTrainerProfileCommand command);

    TrainerProfileDetail update(UpdateTrainerProfileCommand command);
}
