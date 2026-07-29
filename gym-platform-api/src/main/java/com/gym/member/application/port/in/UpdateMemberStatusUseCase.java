package com.gym.member.application.port.in;

import com.gym.member.application.command.UpdateMemberStatusCommand;
import com.gym.member.application.view.MemberDetail;

@FunctionalInterface
public interface UpdateMemberStatusUseCase {
    MemberDetail handle(String code, UpdateMemberStatusCommand command);
}
