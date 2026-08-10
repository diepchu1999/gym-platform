package com.gym.equipment.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EquipmentAccessTests {
    @Test
    void rejectsRoomThatDoesNotBelongToTheAssetBranch() {
        BranchRef branch = new BranchRef(10L, "HCM-Q1", "District 1", true);
        BranchRoomDirectory rooms = mock(BranchRoomDirectory.class);
        when(rooms.findRefByBranchAndCode(branch.code(), "ROOM-01"))
                .thenReturn(Optional.of(new BranchRoomRef(
                        20L,
                        99L,
                        branch.code(),
                        "ROOM-01",
                        "Wrong branch room",
                        "GYM_FLOOR",
                        "AVAILABLE",
                        null
                )));
        EquipmentAccess access = new EquipmentAccess(
                mock(BranchDirectory.class),
                rooms,
                mock(BranchAuthorizationService.class)
        );

        DomainException exception = assertThrows(
                DomainException.class,
                () -> access.requireRoom(branch, "ROOM-01")
        );

        assertEquals(
                "Room ROOM-01 does not belong to branch HCM-Q1",
                exception.getMessage()
        );
    }
}
