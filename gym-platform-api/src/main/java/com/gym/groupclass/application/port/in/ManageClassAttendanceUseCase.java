package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.command.MarkClassAttendanceCommand;
import com.gym.groupclass.application.view.ClassBookingDetail;

public interface ManageClassAttendanceUseCase {
    ClassBookingDetail handle(MarkClassAttendanceCommand command);
}
