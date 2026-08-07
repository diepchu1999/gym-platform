package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.command.CreateClassSessionCommand;
import com.gym.groupclass.application.view.ClassSessionDetail;

public interface CreateClassSessionUseCase {
    ClassSessionDetail handle(CreateClassSessionCommand command);
}
