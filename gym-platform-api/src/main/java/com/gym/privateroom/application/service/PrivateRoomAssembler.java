package com.gym.privateroom.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomRef;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.view.PrivateRoomDetail;

final class PrivateRoomAssembler {
    private PrivateRoomAssembler() {
    }

    static PrivateRoomDetail toDetail(
            ReadPrivateRoomPort.PrivateRoomSource source,
            BranchRef branch,
            BranchRoomRef branchRoom
    ) {
        return new PrivateRoomDetail(
                source.code(),
                branch.code(),
                branch.name(),
                branchRoom.code(),
                branchRoom.name(),
                source.name(),
                source.capacity(),
                source.hourlyPrice(),
                source.currency(),
                source.status(),
                source.createdAt(),
                source.updatedAt()
        );
    }
}
