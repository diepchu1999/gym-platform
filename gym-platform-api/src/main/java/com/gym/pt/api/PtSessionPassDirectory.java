package com.gym.pt.api;

import java.util.Optional;

public interface PtSessionPassDirectory {
    Optional<PtSessionPassRef> findBySourceOrderId(long sourceOrderId);
}
