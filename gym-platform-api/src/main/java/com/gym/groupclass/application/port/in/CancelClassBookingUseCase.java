package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.command.CancelClassBookingCommand;
import com.gym.groupclass.application.view.ClassBookingCancellationDetail;

public interface CancelClassBookingUseCase {
    ClassBookingCancellationDetail handle(CancelClassBookingCommand command);
}
