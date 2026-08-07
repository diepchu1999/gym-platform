package com.gym.pt.application.port.in;

import com.gym.pt.application.query.GetPackagePlanTierQuery;
import com.gym.pt.application.view.PackagePlanTierDetail;

public interface GetPackagePlanTierUseCase {
    PackagePlanTierDetail handle(GetPackagePlanTierQuery query);
}
