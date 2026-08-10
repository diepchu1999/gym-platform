package com.gym.pt.domain;

import com.gym.shared.error.DomainException;

public final class PtTierEligibilityPolicy {
    private PtTierEligibilityPolicy() {
    }

    public static void requireEligible(
            PtSessionPass pass,
            long trainerTierId,
            String trainerCode,
            String trainerTierName,
            boolean hasCompletedSession
    ) {
        if (pass.trainerTierScopeId() == trainerTierId || hasCompletedSession) {
            return;
        }
        throw DomainException.validation(
                "PT " + trainerCode + " đã chuyển sang hạng "
                        + trainerTierName + ". Pass " + pass.code()
                        + " thuộc hạng " + pass.trainerTierName()
                        + " và chưa từng có buổi hoàn thành với PT này, nên cần mua pass hạng "
                        + trainerTierName + " hoặc chọn PT khác thuộc hạng "
                        + pass.trainerTierName() + "."
        );
    }
}
