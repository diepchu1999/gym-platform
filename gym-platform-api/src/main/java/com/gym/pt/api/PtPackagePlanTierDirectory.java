package com.gym.pt.api;

import java.util.Optional;

public interface PtPackagePlanTierDirectory {
    Optional<PtPackagePlanTierRef> findByPackagePlanId(long packagePlanId);
}
