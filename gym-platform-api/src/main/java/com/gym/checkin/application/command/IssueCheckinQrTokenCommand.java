package com.gym.checkin.application.command;

import com.gym.shared.validation.Validations;

public record IssueCheckinQrTokenCommand(String memberCode, String branchCode) {
    public static IssueCheckinQrTokenCommand from(String memberCode, String branchCode) {
        return new IssueCheckinQrTokenCommand(
                Validations.requireText(memberCode, "memberCode"),
                Validations.requireText(branchCode, "branchCode")
        );
    }
}
