package com.gym.massage.application.port.in;

import com.gym.massage.application.command.ReplaceMassageStaffAvailabilityCommand;
import com.gym.massage.application.view.MassageStaffAvailabilityDetail;

public interface ManageMassageStaffAvailabilityUseCase {
    MassageStaffAvailabilityDetail replace(ReplaceMassageStaffAvailabilityCommand command);
}
