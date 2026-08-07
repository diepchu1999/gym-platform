package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.command.CreateClassTypeCommand;
import com.gym.groupclass.application.view.ClassTypeDetail;

public interface CreateClassTypeUseCase {
    ClassTypeDetail handle(CreateClassTypeCommand command);
}
