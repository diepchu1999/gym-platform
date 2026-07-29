package com.gym.member.application.command;

import com.gym.member.domain.MemberStatus;
import com.gym.shared.validation.Enums;

public record UpdateMemberStatusCommand(MemberStatus status) {
    public static UpdateMemberStatusCommand from(String status) {
        return new UpdateMemberStatusCommand(
                Enums.requireStrict(MemberStatus.class, "status", status)
        );
    }
}
