package com.gym.crm.application.port.in;

import com.gym.crm.application.command.CareTaskActionCommand;
import com.gym.crm.application.command.CompleteCareTaskCommand;
import com.gym.crm.application.command.CreateCareNoteCommand;
import com.gym.crm.application.command.CreateCareTaskCommand;
import com.gym.crm.application.view.CareNoteDetail;
import com.gym.crm.application.view.CareTaskDetail;

public interface ManageCareUseCase {
    CareTaskDetail createTask(CreateCareTaskCommand command);

    CareTaskDetail startTask(CareTaskActionCommand command);

    CareTaskDetail completeTask(CompleteCareTaskCommand command);

    CareTaskDetail cancelTask(CareTaskActionCommand command);

    CareNoteDetail addNote(CreateCareNoteCommand command);
}
