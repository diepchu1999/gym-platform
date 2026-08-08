package com.gym.equipment.application.port.in;

import com.gym.equipment.application.command.AssignMaintenanceTicketCommand;
import com.gym.equipment.application.command.MaintenanceTicketActionCommand;
import com.gym.equipment.application.command.ResolveMaintenanceTicketCommand;
import com.gym.equipment.application.view.MaintenanceTicketDetail;

public interface ManageMaintenanceTicketUseCase {
    MaintenanceTicketDetail assign(AssignMaintenanceTicketCommand command);

    MaintenanceTicketDetail start(MaintenanceTicketActionCommand command);

    MaintenanceTicketDetail waitForCustomer(MaintenanceTicketActionCommand command);

    MaintenanceTicketDetail resolve(ResolveMaintenanceTicketCommand command);

    MaintenanceTicketDetail close(MaintenanceTicketActionCommand command);
}
