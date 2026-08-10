package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.command.InterruptPrivateRoomBookingCommand;
import com.gym.privateroom.application.view.PrivateRoomBookingInterruptionDetail;

public interface InterruptPrivateRoomBookingUseCase {
    PrivateRoomBookingInterruptionDetail handle(InterruptPrivateRoomBookingCommand command);
}
