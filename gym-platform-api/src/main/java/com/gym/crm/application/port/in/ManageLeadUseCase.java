package com.gym.crm.application.port.in;

import com.gym.crm.application.command.ConvertLeadCommand;
import com.gym.crm.application.command.CreateLeadCommand;
import com.gym.crm.application.command.LeadActionCommand;
import com.gym.crm.application.view.LeadDetail;

public interface ManageLeadUseCase {
    LeadDetail create(CreateLeadCommand command);

    LeadDetail markContacted(LeadActionCommand command);

    LeadDetail markInterested(LeadActionCommand command);

    LeadDetail markVisited(LeadActionCommand command);

    LeadDetail markTrialRegistered(LeadActionCommand command);

    LeadDetail convert(ConvertLeadCommand command);

    LeadDetail markLost(LeadActionCommand command);
}
