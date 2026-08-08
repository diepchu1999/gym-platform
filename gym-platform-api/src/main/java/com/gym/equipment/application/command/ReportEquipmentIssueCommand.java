package com.gym.equipment.application.command;

import com.gym.equipment.domain.MaintenancePriority;
import com.gym.equipment.domain.MaintenanceReporterType;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

public record ReportEquipmentIssueCommand(
        String assetCode,
        MaintenanceReporterType reporterType,
        String memberCode,
        String issueDescription,
        MaintenancePriority priority,
        String imageKey,
        String keycloakUserId
) {
    public static ReportEquipmentIssueCommand byStaff(
            String assetCode,
            String issueDescription,
            String priority,
            String imageKey,
            String keycloakUserId
    ) {
        return create(
                assetCode,
                MaintenanceReporterType.STAFF,
                null,
                issueDescription,
                priority,
                imageKey,
                keycloakUserId
        );
    }

    public static ReportEquipmentIssueCommand byMember(
            String assetCode,
            String memberCode,
            String issueDescription,
            String priority,
            String imageKey,
            String keycloakUserId
    ) {
        return create(
                assetCode,
                MaintenanceReporterType.MEMBER,
                EquipmentCommandValidation.requiredText(memberCode, "memberCode", 40),
                issueDescription,
                priority,
                imageKey,
                keycloakUserId
        );
    }

    private static ReportEquipmentIssueCommand create(
            String assetCode,
            MaintenanceReporterType reporterType,
            String memberCode,
            String issueDescription,
            String priority,
            String imageKey,
            String keycloakUserId
    ) {
        String normalizedImageKey = EquipmentCommandValidation.optionalText(
                imageKey,
                "imageKey",
                255
        );
        if (normalizedImageKey != null
                && (normalizedImageKey.startsWith("http://")
                || normalizedImageKey.startsWith("https://"))) {
            throw com.gym.shared.error.DomainException.validation(
                    "imageKey must be an object key, not a public URL"
            );
        }
        return new ReportEquipmentIssueCommand(
                EquipmentCommandValidation.requiredText(assetCode, "assetCode", 40),
                reporterType,
                memberCode,
                EquipmentCommandValidation.requiredText(
                        issueDescription,
                        "issueDescription",
                        4_000
                ),
                priority == null || priority.isBlank()
                        ? MaintenancePriority.MEDIUM
                        : Enums.requireStrict(MaintenancePriority.class, "priority", priority),
                normalizedImageKey,
                Validations.requireText(keycloakUserId, "keycloakUserId")
        );
    }
}
