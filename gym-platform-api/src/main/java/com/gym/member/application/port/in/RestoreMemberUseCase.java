package com.gym.member.application.port.in;

import com.gym.member.application.command.RestoreMemberCommand;
import com.gym.member.application.view.MemberDetail;

@FunctionalInterface
public interface RestoreMemberUseCase {
    MemberDetail handle(String memberCode, RestoreMemberCommand command);
}
