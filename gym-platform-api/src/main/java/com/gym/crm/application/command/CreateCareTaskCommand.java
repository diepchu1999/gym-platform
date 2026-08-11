package com.gym.crm.application.command;

import com.gym.crm.domain.CareTaskType;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.OffsetDateTime;

public record CreateCareTaskCommand(
        String branchCode,
        String memberCode,
        String leadCode,
        CareTaskType taskType,
        String assigneeEmployeeCode,
        OffsetDateTime dueAt,
        String note,
        String keycloakUserId
) {
    public static CreateCareTaskCommand from(
            String branchCode,
            String memberCode,
            String leadCode,
            String taskType,
            String assigneeEmployeeCode,
            OffsetDateTime dueAt,
            String note,
            String keycloakUserId
    ) {
        String normalizedMember = CrmCommandValidation.optional(memberCode, "memberCode", 40);
        String normalizedLead = CrmCommandValidation.optional(leadCode, "leadCode", 30);
        if (normalizedMember == null && normalizedLead == null) {
            throw DomainException.validation("memberCode or leadCode is required");
        }
        if (dueAt == null) {
            throw DomainException.validation("dueAt is required");
        }
        return new CreateCareTaskCommand(
                CrmCommandValidation.required(branchCode, "branchCode", 30),
                normalizedMember,
                normalizedLead,
                Enums.parseStrict(CareTaskType.class, "taskType", taskType),
                CrmCommandValidation.required(assigneeEmployeeCode, "assigneeEmployeeCode", 40),
                dueAt,
                CrmCommandValidation.optional(note, "note", 4_000),
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
