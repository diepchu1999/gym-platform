package com.gym.pt.application.port.in;

import com.gym.pt.application.command.CreateTrainerTierCommand;
import com.gym.pt.application.command.MapPackagePlanTierCommand;
import com.gym.pt.application.command.UpdateTrainerTierCommand;
import com.gym.pt.application.view.PackagePlanTierDetail;
import com.gym.pt.application.view.TrainerTierDetail;

public interface ManageTrainerTierUseCase {
    TrainerTierDetail create(CreateTrainerTierCommand command);

    TrainerTierDetail update(UpdateTrainerTierCommand command);

    PackagePlanTierDetail mapPackagePlan(MapPackagePlanTierCommand command);
}
