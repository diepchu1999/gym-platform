package com.gym.kyc.application.port.in;

import com.gym.kyc.application.query.ListMemberKycRequestsQuery;
import com.gym.kyc.application.view.KycRequestDetail;

import java.util.List;

@FunctionalInterface
public interface ListMemberKycRequestsUseCase {
    List<KycRequestDetail> handle(ListMemberKycRequestsQuery query);
}
