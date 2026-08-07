package com.gym.privateroom.application.command;

import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreatePrivateRoomCommandTests {
    @Test
    void normalizesCatalogInput() {
        CreatePrivateRoomCommand command = CreatePrivateRoomCommand.from(
                " HCM-Q1 ",
                " ROOM-01 ",
                " VIP Room 1 ",
                4,
                new BigDecimal("300000.00"),
                "vnd",
                " subject "
        );

        assertEquals("HCM-Q1", command.branchCode());
        assertEquals("ROOM-01", command.branchRoomCode());
        assertEquals("VIP Room 1", command.name());
        assertEquals(4, command.capacity());
        assertEquals("VND", command.currency());
    }

    @Test
    void rejectsNegativeHourlyPrice() {
        assertThrows(
                DomainException.class,
                () -> CreatePrivateRoomCommand.from(
                        "HCM-Q1",
                        "ROOM-01",
                        "VIP Room 1",
                        4,
                        new BigDecimal("-1"),
                        "VND",
                        "subject"
                )
        );
    }
}
