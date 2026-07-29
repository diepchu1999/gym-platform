package com.gym.checkin.application.port.out;

import com.gym.checkin.domain.CheckinToken;

import java.time.OffsetDateTime;

public interface WriteCheckinTokenPort {
    void save(CheckinToken token);

    int consumeActiveNonce(String nonce, OffsetDateTime usedAt);
}
