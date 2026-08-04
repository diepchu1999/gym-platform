package com.gym.membership.api;

import java.util.Optional;

public interface PackagePlanDirectory {
    Optional<PackagePlanRef> findRefById(long id);

    Optional<PackagePlanRef> findRefByCode(String code);
}
