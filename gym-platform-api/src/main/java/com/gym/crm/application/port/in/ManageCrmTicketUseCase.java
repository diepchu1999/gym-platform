package com.gym.crm.application.port.in;

import com.gym.crm.application.command.AssignCrmTicketCommand;
import com.gym.crm.application.command.CreateCrmTicketCommand;
import com.gym.crm.application.command.CrmTicketActionCommand;
import com.gym.crm.application.command.ResolveCrmTicketCommand;
import com.gym.crm.application.view.CrmTicketDetail;

public interface ManageCrmTicketUseCase {
    CrmTicketDetail create(CreateCrmTicketCommand command);

    CrmTicketDetail assign(AssignCrmTicketCommand command);

    CrmTicketDetail start(CrmTicketActionCommand command);

    CrmTicketDetail waitForCustomer(CrmTicketActionCommand command);

    CrmTicketDetail resume(CrmTicketActionCommand command);

    CrmTicketDetail resolve(ResolveCrmTicketCommand command);

    CrmTicketDetail close(CrmTicketActionCommand command);
}
