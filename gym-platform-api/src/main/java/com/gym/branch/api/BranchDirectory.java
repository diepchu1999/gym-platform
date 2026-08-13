package com.gym.branch.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BranchDirectory {
    boolean existsById(long id);

    Optional<BranchRef> findRefById(long id);

    Optional<BranchRef> findRefByCode(String code);

    List<BranchRef> findRefsByIds(Collection<Long> ids);

    List<BranchRef> listActiveRefs();
}
