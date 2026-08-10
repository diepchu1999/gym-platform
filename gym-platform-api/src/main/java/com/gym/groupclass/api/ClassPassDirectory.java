package com.gym.groupclass.api;

import java.util.Optional;

public interface ClassPassDirectory {
    Optional<ClassPassRef> findBySourceOrderId(long sourceOrderId);
}
