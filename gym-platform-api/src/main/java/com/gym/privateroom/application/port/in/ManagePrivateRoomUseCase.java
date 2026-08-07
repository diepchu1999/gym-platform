package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.command.CreatePrivateRoomCommand;
import com.gym.privateroom.application.command.PrivateRoomActionCommand;
import com.gym.privateroom.application.command.UpdatePrivateRoomCommand;
import com.gym.privateroom.application.view.PrivateRoomDetail;

public interface ManagePrivateRoomUseCase {
    PrivateRoomDetail create(CreatePrivateRoomCommand command);

    PrivateRoomDetail update(UpdatePrivateRoomCommand command);

    PrivateRoomDetail enterMaintenance(PrivateRoomActionCommand command);

    PrivateRoomDetail close(PrivateRoomActionCommand command);

    PrivateRoomDetail reopen(PrivateRoomActionCommand command);

    PrivateRoomDetail completeCleaning(PrivateRoomActionCommand command);
}
