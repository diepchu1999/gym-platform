package com.gym.checkin.application.port.out;

import java.time.Duration;

public interface CheckinTokenCachePort {
    void storeActiveNonce(String nonce, Duration ttl);

    boolean consumeNonce(String nonce);

    boolean acquireDuplicateScanLock(long memberId, Duration ttl);
}
