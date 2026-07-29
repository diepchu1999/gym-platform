package com.gym.checkin.application.port.in;

import com.gym.checkin.application.command.ScanCheckinCommand;
import com.gym.checkin.application.view.CheckinScanView;

@FunctionalInterface
public interface ScanCheckinUseCase {
    CheckinScanView handle(ScanCheckinCommand command);
}
