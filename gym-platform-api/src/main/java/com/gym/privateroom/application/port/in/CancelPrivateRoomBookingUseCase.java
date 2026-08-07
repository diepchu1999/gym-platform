package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.command.CancelPrivateRoomBookingCommand;
import com.gym.privateroom.application.view.PrivateRoomBookingCancellationDetail;

public interface CancelPrivateRoomBookingUseCase {
    PrivateRoomBookingCancellationDetail handle(CancelPrivateRoomBookingCommand command);
}
