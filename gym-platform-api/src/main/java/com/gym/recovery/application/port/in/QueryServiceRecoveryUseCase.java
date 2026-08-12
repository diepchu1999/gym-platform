package com.gym.recovery.application.port.in;

import com.gym.recovery.application.view.InterruptionRecoveryView;
import com.gym.recovery.application.view.RefundView;
import com.gym.recovery.application.view.GroupInterruptionRecoveryView;
import com.gym.shared.api.PageResponse;

public interface QueryServiceRecoveryUseCase {
    InterruptionRecoveryView getInterruption(String code, String keycloakUserId);

    PageResponse<InterruptionRecoveryView> findInterruptions(
            String branchCode,
            String approvalStatus,
            int pageIndex,
            int size,
            String keycloakUserId
    );

    GroupInterruptionRecoveryView getGroupInterruption(
            String incidentCode,
            String keycloakUserId
    );

    PageResponse<GroupInterruptionRecoveryView> findGroupInterruptions(
            String branchCode,
            String approvalStatus,
            int pageIndex,
            int size,
            String keycloakUserId
    );

    RefundView getRefund(String code, String keycloakUserId);

    PageResponse<RefundView> findRefunds(
            String branchCode,
            String status,
            int pageIndex,
            int size,
            String keycloakUserId
    );
}
