package com.gym.groupclass.application.command;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateClassSessionCommandTests {
    @Test
    void normalizesTextAndBuildsTheSessionPeriod() {
        CreateClassSessionCommand command = CreateClassSessionCommand.from(
                " GCT-000001 ",
                " HCM-Q1 ",
                " ROOM-01 ",
                " STF-001 ",
                "2026-08-10T10:00:00+07:00",
                "2026-08-10T11:00:00+07:00",
                20,
                " subject "
        );

        assertEquals("GCT-000001", command.classTypeCode());
        assertEquals("HCM-Q1", command.branchCode());
        assertEquals("ROOM-01", command.roomCode());
        assertEquals("STF-001", command.instructorEmployeeCode());
        assertEquals("subject", command.keycloakUserId());
        assertEquals(20, command.capacity());
        assertEquals(
                OffsetDateTime.parse("2026-08-10T10:00:00+07:00"),
                command.period().startTime()
        );
    }

    @Test
    void rejectsAWindowThatDoesNotEndAfterItStarts() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> CreateClassSessionCommand.from(
                        "GCT-000001",
                        "HCM-Q1",
                        "ROOM-01",
                        "STF-001",
                        "2026-08-10T10:00:00+07:00",
                        "2026-08-10T10:00:00+07:00",
                        20,
                        "subject"
                )
        );

        assertEquals("endTime must be after startTime", exception.getMessage());
    }

    @Test
    void rejectsNonPositiveCapacity() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> CreateClassSessionCommand.from(
                        "GCT-000001",
                        "HCM-Q1",
                        "ROOM-01",
                        "STF-001",
                        "2026-08-10T10:00:00+07:00",
                        "2026-08-10T11:00:00+07:00",
                        0,
                        "subject"
                )
        );

        assertEquals("capacity must be > 0", exception.getMessage());
    }
}
