package com.gym.finance.application.port.in;

import com.gym.finance.application.command.ApproveInstallmentCommand;
import com.gym.finance.application.command.CreateInstallmentCommand;
import com.gym.finance.application.command.InstallmentActionCommand;
import com.gym.finance.application.command.RejectInstallmentCommand;
import com.gym.finance.application.view.InstallmentDetail;

public interface ManageInstallmentUseCase {
    InstallmentDetail create(CreateInstallmentCommand command);

    InstallmentDetail submit(InstallmentActionCommand command);

    InstallmentDetail markPendingProviderApproval(InstallmentActionCommand command);

    InstallmentDetail approve(ApproveInstallmentCommand command);

    InstallmentDetail reject(RejectInstallmentCommand command);

    InstallmentDetail disburse(InstallmentActionCommand command);
}
