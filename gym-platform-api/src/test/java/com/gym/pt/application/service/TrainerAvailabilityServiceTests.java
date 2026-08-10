package com.gym.pt.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.ReplaceOwnTrainerAvailabilityCommand;
import com.gym.pt.application.command.ReplaceTrainerAvailabilityCommand;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffPrincipalRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TrainerAvailabilityServiceTests {
    private static final BranchRef BRANCH = new BranchRef(2L, "HCM-Q1", "District 1", true);
    private static final StaffPrincipalRef TRAINER_STAFF = new StaffPrincipalRef(
            3L,
            4L,
            "STF-PT-01",
            "Trainer One"
    );
    private static final ReadPtPort.TrainerProfileSource TRAINER =
            new ReadPtPort.TrainerProfileSource(
                    5L,
                    "PTR-000001",
                    TRAINER_STAFF.id(),
                    BRANCH.id(),
                    6L,
                    "PTT-000001",
                    "Senior",
                    "Strength",
                    new BigDecimal("500000"),
                    "VND",
                    TrainerProfileStatus.ACTIVE,
                    OffsetDateTime.parse("2026-08-07T03:00:00Z"),
                    OffsetDateTime.parse("2026-08-07T03:00:00Z")
            );

    private ReadPtPort readPort;
    private WritePtPort writePort;
    private BranchAuthorizationService authorizationService;
    private TrainerAvailabilityService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadPtPort.class);
        writePort = mock(WritePtPort.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        authorizationService = mock(BranchAuthorizationService.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new TrainerAvailabilityService(
                readPort,
                writePort,
                branchDirectory,
                authorizationService,
                outboxRecorder,
                Clock.fixed(Instant.parse("2026-08-07T03:00:00Z"), ZoneOffset.UTC)
        );

        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(readPort.findTrainerByCode(TRAINER.code())).thenReturn(Optional.of(TRAINER));
        when(readPort.listAvailability(TRAINER.id())).thenReturn(List.of());
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(TRAINER_STAFF);
        when(writePort.lockTrainer(TRAINER.id())).thenReturn(true);
    }

    @Test
    void locksTrainerBeforeReplacingAvailability() {
        ReplaceTrainerAvailabilityCommand command = ReplaceTrainerAvailabilityCommand.from(
                TRAINER.code(),
                List.of(new ReplaceTrainerAvailabilityCommand.AvailabilityInput(
                        1,
                        "06:00",
                        "12:00"
                )),
                "subject"
        );

        service.replace(command);

        InOrder writes = inOrder(writePort);
        writes.verify(writePort).lockTrainer(TRAINER.id());
        writes.verify(writePort).replaceAvailability(
                TRAINER.id(),
                TRAINER.branchId(),
                command.availability()
        );
    }

    @Test
    void rejectsOwnScheduleWhenAuthorizedStaffDoesNotOwnTrainerProfile() {
        StaffPrincipalRef otherStaff = new StaffPrincipalRef(
                9L,
                10L,
                "STF-OTHER",
                "Other"
        );
        when(authorizationService.resolveStaffPrincipal("subject"))
                .thenReturn(TRAINER_STAFF);
        when(readPort.findTrainerByStaffId(TRAINER_STAFF.id()))
                .thenReturn(Optional.of(TRAINER));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(otherStaff);

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.replaceOwn(ReplaceOwnTrainerAvailabilityCommand.from(
                        List.of(),
                        "subject"
                ))
        );

        assertEquals(
                "Personal trainers may manage only their own availability",
                exception.getMessage()
        );
        verify(writePort, never()).replaceAvailability(anyLong(), anyLong(), any());
    }
}
