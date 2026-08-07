package com.gym.privateroom.application.port.in;

import com.gym.privateroom.application.command.PrivateRoomBookingActionCommand;
import com.gym.privateroom.application.view.PrivateRoomBookingDetail;

public interface ManagePrivateRoomBookingLifecycleUseCase {
    PrivateRoomBookingDetail checkIn(PrivateRoomBookingActionCommand command);

    PrivateRoomBookingDetail markNoShow(PrivateRoomBookingActionCommand command);

    PrivateRoomBookingDetail start(PrivateRoomBookingActionCommand command);

    PrivateRoomBookingDetail complete(PrivateRoomBookingActionCommand command);
}
