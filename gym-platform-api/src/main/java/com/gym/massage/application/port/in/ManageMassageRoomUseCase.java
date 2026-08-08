package com.gym.massage.application.port.in;

import com.gym.massage.application.command.CreateMassageRoomCommand;
import com.gym.massage.application.command.MassageRoomActionCommand;
import com.gym.massage.application.command.UpdateMassageRoomCommand;
import com.gym.massage.application.view.MassageRoomDetail;

public interface ManageMassageRoomUseCase {
    MassageRoomDetail create(CreateMassageRoomCommand command);

    MassageRoomDetail update(UpdateMassageRoomCommand command);

    MassageRoomDetail enterMaintenance(MassageRoomActionCommand command);

    MassageRoomDetail close(MassageRoomActionCommand command);

    MassageRoomDetail reopen(MassageRoomActionCommand command);

    MassageRoomDetail completeCleaning(MassageRoomActionCommand command);
}
