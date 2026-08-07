package com.gym.groupclass.application.port.in;

import com.gym.groupclass.application.command.ClassSessionActionCommand;
import com.gym.groupclass.application.view.ClassSessionDetail;

public interface ManageClassSessionLifecycleUseCase {
    ClassSessionDetail open(ClassSessionActionCommand command);

    ClassSessionDetail start(ClassSessionActionCommand command);

    ClassSessionDetail complete(ClassSessionActionCommand command);

    ClassSessionDetail cancel(ClassSessionActionCommand command);
}
