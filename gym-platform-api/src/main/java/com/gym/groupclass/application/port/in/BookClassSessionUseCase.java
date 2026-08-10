package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.command.BookClassSessionCommand;
import com.gym.groupclass.application.view.ClassBookingDetail;

public interface BookClassSessionUseCase {
    ClassBookingDetail handle(BookClassSessionCommand command);
}
