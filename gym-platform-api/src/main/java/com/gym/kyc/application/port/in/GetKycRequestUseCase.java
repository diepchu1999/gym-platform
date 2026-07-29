package com.gym.kyc.application.port.in;

import com.gym.kyc.application.query.GetKycRequestQuery;
import com.gym.kyc.application.view.KycRequestDetail;

@FunctionalInterface
public interface GetKycRequestUseCase {
    KycRequestDetail handle(GetKycRequestQuery query);
}
