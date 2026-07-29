package com.gym.checkin.application.port.in;

import com.gym.checkin.application.command.IssueCheckinQrTokenCommand;
import com.gym.checkin.application.view.CheckinQrTokenView;

@FunctionalInterface
public interface IssueCheckinQrTokenUseCase {
    CheckinQrTokenView handle(IssueCheckinQrTokenCommand command);
}
