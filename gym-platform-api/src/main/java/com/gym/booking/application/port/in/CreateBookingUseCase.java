package com.gym.booking.application.port.in;

import com.gym.booking.application.command.CreateBookingCommand;
import com.gym.booking.application.view.CreatedBookingDetail;

public interface CreateBookingUseCase {
    CreatedBookingDetail handle(CreateBookingCommand command);
}
