package com.gym.booking.application.command;

import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingType;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CreateBookingCommandTests {
    @Test
    void normalizesGenericResourceBooking() {
        CreateBookingCommand command = CreateBookingCommand.from(
                " MEM-001 ",
                " hcm-q1 ",
                "private_room",
                "2026-08-05T10:00:00+07:00",
                "2026-08-05T11:30:00+07:00",
                List.of(new CreateBookingCommand.ResourceInput("private_room", 12L)),
                "subject"
        );

        assertEquals("MEM-001", command.memberCode());
        assertEquals("hcm-q1", command.branchCode());
        assertEquals(BookingType.PRIVATE_ROOM, command.bookingType());
        assertEquals(BookingResourceType.PRIVATE_ROOM, command.resources().getFirst().type());
    }

    @Test
    void rejectsGroupClassFromGenericEndpointContract() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> CreateBookingCommand.from(
                        "MEM-001",
                        "HCM-Q1",
                        "GROUP_CLASS",
                        "2026-08-05T10:00:00+07:00",
                        "2026-08-05T11:00:00+07:00",
                        List.of(new CreateBookingCommand.ResourceInput("TRAINER", 12L)),
                        "subject"
                )
        );

        assertEquals(
                "GROUP_CLASS must be booked through its owning module",
                exception.getMessage()
        );
    }

    @Test
    void rejectsPtFromGenericEndpointContract() {
        DomainException exception = assertThrows(
                DomainException.class,
                () -> CreateBookingCommand.from(
                        "MEM-001",
                        "HCM-Q1",
                        "PT",
                        "2026-08-05T10:00:00+07:00",
                        "2026-08-05T11:30:00+07:00",
                        List.of(new CreateBookingCommand.ResourceInput("TRAINER", 12L)),
                        "subject"
                )
        );

        assertEquals(
                "PT must be booked through its owning module",
                exception.getMessage()
        );
    }

    @Test
    void rejectsDuplicateResourceReferences() {
        CreateBookingCommand.ResourceInput resource =
                new CreateBookingCommand.ResourceInput("PRIVATE_ROOM", 7L);

        DomainException exception = assertThrows(
                DomainException.class,
                () -> CreateBookingCommand.from(
                        "MEM-001",
                        "HCM-Q1",
                        "PRIVATE_ROOM",
                        "2026-08-05T10:00:00+07:00",
                        "2026-08-05T11:00:00+07:00",
                        List.of(resource, resource),
                        "subject"
                )
        );

        assertEquals("resources must not contain duplicates", exception.getMessage());
    }
}
