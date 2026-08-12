package com.gym.massage.application.port.in;

import com.gym.massage.application.command.InterruptMassageBookingCommand;
import com.gym.massage.application.view.MassageBookingInterruptionDetail;

public interface InterruptMassageBookingUseCase {
    MassageBookingInterruptionDetail handle(InterruptMassageBookingCommand command);
}
