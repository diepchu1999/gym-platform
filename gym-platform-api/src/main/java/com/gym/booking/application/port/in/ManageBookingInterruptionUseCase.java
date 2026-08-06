package com.gym.booking.application.port.in;

import com.gym.booking.application.command.InterruptBookingCommand;
import com.gym.booking.application.command.ReassignBookingResourceCommand;
import com.gym.booking.application.view.BookingInterruptionDetail;
import com.gym.booking.application.view.BookingResourceReassignmentDetail;

public interface ManageBookingInterruptionUseCase {
    BookingInterruptionDetail interrupt(InterruptBookingCommand command);

    BookingResourceReassignmentDetail reassignResource(
            ReassignBookingResourceCommand command
    );
}
