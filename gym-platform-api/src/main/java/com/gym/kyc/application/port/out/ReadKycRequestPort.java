package com.gym.kyc.application.port.out;

import com.gym.kyc.domain.KycRequest;

import java.util.List;
import java.util.Optional;

public interface ReadKycRequestPort {
    Optional<KycRequest> getByCode(String requestCode);

    List<KycRequest> listByMemberId(long memberId);

    boolean existsApprovedByMemberId(long memberId);

    Optional<KycRequest> findApprovedByMemberId(long memberId);
}
