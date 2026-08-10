package com.gym.massage.application.port.in;

import com.gym.massage.application.command.CreateMassageServiceCommand;
import com.gym.massage.application.command.UpdateMassageServiceCommand;
import com.gym.massage.application.view.MassageServiceDetail;

public interface ManageMassageServiceUseCase {
    MassageServiceDetail create(CreateMassageServiceCommand command);

    MassageServiceDetail update(UpdateMassageServiceCommand command);
}
