package com.gym.massage.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomRef;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.view.MassageRoomDetail;
import com.gym.massage.application.view.MassageServiceDetail;

final class MassageAssemblers {
    private MassageAssemblers() {
    }

    static MassageServiceDetail service(ReadMassagePort.MassageServiceSource source) {
        return new MassageServiceDetail(
                source.code(),
                source.name(),
                source.durationMinutes(),
                source.price(),
                source.currency(),
                source.active(),
                source.createdAt(),
                source.updatedAt()
        );
    }

    static MassageRoomDetail room(
            ReadMassagePort.MassageRoomSource source,
            BranchRef branch,
            BranchRoomRef physicalRoom
    ) {
        return new MassageRoomDetail(
                source.code(),
                branch.code(),
                branch.name(),
                physicalRoom.code(),
                physicalRoom.name(),
                source.name(),
                source.status(),
                source.createdAt(),
                source.updatedAt()
        );
    }
}
