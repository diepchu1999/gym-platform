package com.gym.booking.application.port.in;

import com.gym.booking.application.command.BookingActionCommand;
import com.gym.booking.application.command.CancelBookingCommand;
import com.gym.booking.application.view.BookingActionDetail;
import com.gym.booking.application.view.BookingCancellationDetail;

public interface ManageBookingLifecycleUseCase {
    BookingActionDetail checkIn(BookingActionCommand command);

    BookingActionDetail start(BookingActionCommand command);

    BookingActionDetail complete(BookingActionCommand command);

    BookingActionDetail waitForCustomer(BookingActionCommand command);

    BookingActionDetail markNoShow(BookingActionCommand command);

    BookingCancellationDetail cancelMemberRequested(CancelBookingCommand command);

    BookingCancellationDetail cancelByGym(CancelBookingCommand command);
}
