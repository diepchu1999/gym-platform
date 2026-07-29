package com.gym.checkin.application.port.out;

import java.time.Duration;

public interface DuplicateScanLockPort {
    boolean acquireDuplicateScanLock(long memberId, String ownerToken, Duration ttl);

    void releaseDuplicateScanLock(long memberId, String ownerToken);
}
