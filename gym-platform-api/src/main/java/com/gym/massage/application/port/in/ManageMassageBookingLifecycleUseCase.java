package com.gym.massage.application.port.in;

import com.gym.massage.application.command.MassageBookingActionCommand;
import com.gym.massage.application.view.MassageBookingDetail;

public interface ManageMassageBookingLifecycleUseCase {
    MassageBookingDetail checkIn(MassageBookingActionCommand command);

    MassageBookingDetail markNoShow(MassageBookingActionCommand command);

    MassageBookingDetail start(MassageBookingActionCommand command);

    MassageBookingDetail complete(MassageBookingActionCommand command);
}
