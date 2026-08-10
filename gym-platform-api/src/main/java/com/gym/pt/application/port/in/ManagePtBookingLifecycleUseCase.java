package com.gym.pt.application.port.in;

import com.gym.pt.application.command.PtBookingActionCommand;
import com.gym.pt.application.view.PtBookingDetail;

public interface ManagePtBookingLifecycleUseCase {
    PtBookingDetail checkIn(PtBookingActionCommand command);

    PtBookingDetail markNoShow(PtBookingActionCommand command);

    PtBookingDetail start(PtBookingActionCommand command);

    PtBookingDetail complete(PtBookingActionCommand command);

    PtBookingDetail startOwn(PtBookingActionCommand command);

    PtBookingDetail completeOwn(PtBookingActionCommand command);
}
