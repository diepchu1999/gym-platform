package com.gym.massage.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.massage.application.command.CreateMassageRoomCommand;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MassageRoomCommandServiceTests {
    private static final BranchRef BRANCH = new BranchRef(
            2L,
            "HCM-Q1",
            "District 1",
            true
    );
    private static final BranchRoomRef PHYSICAL_ROOM = new BranchRoomRef(
            3L,
            BRANCH.id(),
            BRANCH.code(),
            "ROOM-MASSAGE-01",
            "Massage Room 1",
            "MASSAGE_ROOM",
            "AVAILABLE",
            2
    );

    private WriteMassagePort writePort;
    private BranchRoomDirectory roomDirectory;
    private MassageRoomCommandService service;

    @BeforeEach
    void setUp() {
        ReadMassagePort readPort = mock(ReadMassagePort.class);
        writePort = mock(WriteMassagePort.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        roomDirectory = mock(BranchRoomDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        service = new MassageRoomCommandService(
                readPort,
                writePort,
                branchDirectory,
                roomDirectory,
                authorizationService,
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC)
        );
        when(branchDirectory.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), PHYSICAL_ROOM.code()))
                .thenReturn(Optional.of(PHYSICAL_ROOM));
    }

    @Test
    void rejectsPhysicalRoomWithTheWrongType() {
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), PHYSICAL_ROOM.code()))
                .thenReturn(Optional.of(room("PRIVATE_ROOM", "AVAILABLE")));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.create(command())
        );

        assertEquals(
                "Physical room must have roomType MASSAGE_ROOM: ROOM-MASSAGE-01",
                exception.getMessage()
        );
        verify(writePort, never()).insertRoom(any());
    }

    @Test
    void rejectsUnavailablePhysicalMassageRoom() {
        when(roomDirectory.findRefByBranchAndCode(BRANCH.code(), PHYSICAL_ROOM.code()))
                .thenReturn(Optional.of(room("MASSAGE_ROOM", "MAINTENANCE")));

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.create(command())
        );

        assertEquals(
                "Physical massage room must be AVAILABLE before assignment: ROOM-MASSAGE-01",
                exception.getMessage()
        );
        verify(writePort, never()).insertRoom(any());
    }

    private static CreateMassageRoomCommand command() {
        return CreateMassageRoomCommand.from(
                BRANCH.code(),
                PHYSICAL_ROOM.code(),
                "Massage Room 1",
                "00000000-0000-0000-0000-000000000001"
        );
    }

    private static BranchRoomRef room(String type, String status) {
        return new BranchRoomRef(
                PHYSICAL_ROOM.id(),
                PHYSICAL_ROOM.branchId(),
                PHYSICAL_ROOM.branchCode(),
                PHYSICAL_ROOM.code(),
                PHYSICAL_ROOM.name(),
                type,
                status,
                PHYSICAL_ROOM.capacity()
        );
    }
}
