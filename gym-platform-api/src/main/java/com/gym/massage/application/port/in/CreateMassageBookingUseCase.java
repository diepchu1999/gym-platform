package com.gym.massage.application.port.in;

import com.gym.massage.application.command.CreateMassageBookingCommand;
import com.gym.massage.application.view.MassageBookingDetail;

public interface CreateMassageBookingUseCase {
    MassageBookingDetail handle(CreateMassageBookingCommand command);
}
