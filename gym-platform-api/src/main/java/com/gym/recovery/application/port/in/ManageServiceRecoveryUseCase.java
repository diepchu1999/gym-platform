package com.gym.recovery.application.port.in;

import com.gym.recovery.application.view.InterruptionRecoveryView;
import com.gym.recovery.application.view.RefundView;
import com.gym.recovery.application.view.GroupInterruptionRecoveryView;

public interface ManageServiceRecoveryUseCase {
    InterruptionRecoveryView approve(
            String interruptionCode,
            String reason,
            String keycloakUserId
    );

    InterruptionRecoveryView reject(
            String interruptionCode,
            String reason,
            String keycloakUserId
    );

    GroupInterruptionRecoveryView approveGroup(
            String incidentCode,
            String reason,
            String keycloakUserId
    );

    GroupInterruptionRecoveryView rejectGroup(
            String incidentCode,
            String reason,
            String keycloakUserId
    );

    RefundView completeRefund(
            String refundCode,
            String completionNote,
            String keycloakUserId
    );
}
