package com.gym.pt.application.port.in;

import com.gym.pt.application.command.InterruptPtBookingCommand;
import com.gym.pt.application.command.ReassignPtTrainerCommand;
import com.gym.pt.application.view.PtBookingDetail;
import com.gym.pt.application.view.PtBookingInterruptionDetail;

public interface ManagePtBookingInterruptionUseCase {
    PtBookingInterruptionDetail interrupt(InterruptPtBookingCommand command);

    PtBookingDetail reassignTrainer(ReassignPtTrainerCommand command);
}
