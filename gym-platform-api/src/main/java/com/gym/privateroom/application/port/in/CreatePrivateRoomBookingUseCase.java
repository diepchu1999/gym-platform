package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.command.CreatePrivateRoomBookingCommand;
import com.gym.privateroom.application.view.PrivateRoomBookingDetail;

public interface CreatePrivateRoomBookingUseCase {
    PrivateRoomBookingDetail handle(CreatePrivateRoomBookingCommand command);
}
