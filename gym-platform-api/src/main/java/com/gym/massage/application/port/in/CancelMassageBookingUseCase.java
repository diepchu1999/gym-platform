package com.gym.massage.application.port.in;

import com.gym.massage.application.command.CancelMassageBookingCommand;
import com.gym.massage.application.view.MassageBookingCancellationDetail;

public interface CancelMassageBookingUseCase {
    MassageBookingCancellationDetail handle(CancelMassageBookingCommand command);
}
