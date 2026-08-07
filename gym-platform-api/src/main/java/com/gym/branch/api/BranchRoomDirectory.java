package com.gym.branch.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BranchRoomDirectory {
    Optional<BranchRoomRef> findRefByBranchAndCode(String branchCode, String roomCode);

    List<BranchRoomRef> findRoomRefsByIds(Collection<Long> ids);
}
