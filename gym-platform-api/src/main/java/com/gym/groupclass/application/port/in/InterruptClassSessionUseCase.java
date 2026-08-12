package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.command.InterruptClassSessionCommand;
import com.gym.groupclass.application.view.ClassSessionIncidentDetail;

public interface InterruptClassSessionUseCase {
    ClassSessionIncidentDetail handle(InterruptClassSessionCommand command);
}
