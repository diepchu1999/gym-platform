package com.gym.pt.application.port.in;

import com.gym.pt.application.command.CancelPtBookingCommand;
import com.gym.pt.application.view.PtBookingCancellationDetail;

public interface CancelPtBookingUseCase {
    PtBookingCancellationDetail handle(CancelPtBookingCommand command);
}
