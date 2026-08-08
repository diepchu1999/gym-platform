package com.gym.equipment.application.port.in;

import com.gym.equipment.application.command.ReportEquipmentIssueCommand;
import com.gym.equipment.application.view.MaintenanceTicketDetail;

public interface ReportEquipmentIssueUseCase {
    MaintenanceTicketDetail report(ReportEquipmentIssueCommand command);
}
