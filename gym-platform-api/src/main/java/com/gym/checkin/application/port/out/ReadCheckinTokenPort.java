package com.gym.checkin.application.port.out;

import com.gym.checkin.domain.CheckinToken;

import java.util.Optional;

public interface ReadCheckinTokenPort {
    Optional<CheckinToken> findByNonce(String nonce);
}
