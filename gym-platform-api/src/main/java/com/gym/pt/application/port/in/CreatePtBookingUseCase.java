package com.gym.pt.application.port.in;

import com.gym.pt.application.command.CreatePtBookingCommand;
import com.gym.pt.application.view.PtBookingDetail;

public interface CreatePtBookingUseCase {
    PtBookingDetail handle(CreatePtBookingCommand command);
}
