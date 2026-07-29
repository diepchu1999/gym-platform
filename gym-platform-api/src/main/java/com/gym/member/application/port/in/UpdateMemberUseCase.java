package com.gym.member.application.port.in;

import com.gym.member.application.command.UpdateMemberCommand;
import com.gym.member.application.view.MemberDetail;

@FunctionalInterface
public interface UpdateMemberUseCase {
    MemberDetail handle(String code, UpdateMemberCommand command);
}
