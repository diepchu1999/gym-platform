package com.gym.pt.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.pt.application.command.CreateTrainerProfileCommand;
import com.gym.pt.application.command.UpdateTrainerProfileCommand;
import com.gym.pt.application.port.out.ReadPtPort;
import com.gym.pt.application.port.out.WritePtPort;
import com.gym.pt.application.view.TrainerProfileDetail;
import com.gym.pt.domain.TrainerProfileStatus;
import com.gym.pt.domain.TrainerTierStatus;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffPrincipalRef;
import com.gym.staff.api.StaffRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TrainerProfileCommandServiceTests {
    private static final BranchRef BRANCH = new BranchRef(2L, "HCM-Q1", "District 1", true);
    private static final RoleRef PT_ROLE = new RoleRef(
            3L,
            "PERSONAL_TRAINER",
            "Personal Trainer",
            "BRANCH"
    );
    private static final StaffRef STAFF = new StaffRef(4L, "STF-PT-01", "Trainer One");
    private static final OffsetDateTime NOW = OffsetDateTime.parse("2026-08-07T03:00:00Z");
    private static final ReadPtPort.TrainerTierSource TIER =
            new ReadPtPort.TrainerTierSource(
                    6L,
                    "PTT-000001",
                    "Senior",
                    null,
                    TrainerTierStatus.ACTIVE,
                    10,
                    NOW,
                    NOW
            );

    private ReadPtPort readPort;
    private WritePtPort writePort;
    private BranchDirectory branchDirectory;
    private StaffDirectory staffDirectory;
    private RoleDirectory roleDirectory;
    private TrainerProfileAssembler assembler;
    private TrainerProfileCommandService service;

    @BeforeEach
    void setUp() {
        readPort = mock(ReadPtPort.class);
        writePort = mock(WritePtPort.class);
        branchDirectory = mock(BranchDirectory.class);
        staffDirectory = mock(StaffDirectory.class);
        roleDirectory = mock(RoleDirectory.class);
        BranchAuthorizationService authorizationService =
                mock(BranchAuthorizationService.class);
        assembler = mock(TrainerProfileAssembler.class);
        OutboxRecorder outboxRecorder = mock(OutboxRecorder.class);
        service = new TrainerProfileCommandService(
                readPort,
                writePort,
                branchDirectory,
                staffDirectory,
                roleDirectory,
                authorizationService,
                assembler,
                outboxRecorder,
                Clock.fixed(Instant.parse("2026-08-07T03:00:00Z"), ZoneOffset.UTC)
        );

        when(branchDirectory.findRefByCode(BRANCH.code())).thenReturn(Optional.of(BRANCH));
        when(branchDirectory.findRefById(BRANCH.id())).thenReturn(Optional.of(BRANCH));
        when(authorizationService.requireBranchPermission(any(), any(), any()))
                .thenReturn(new StaffPrincipalRef(8L, 9L, "ADMIN", "Admin"));
        when(roleDirectory.findRefByCode(PT_ROLE.code())).thenReturn(Optional.of(PT_ROLE));
        when(readPort.findTierByCode(TIER.code())).thenReturn(Optional.of(TIER));
    }

    @Test
    void createsProfileOnlyForActivePtAssignmentAtTheBranch() {
        CreateTrainerProfileCommand command = createCommand();
        ReadPtPort.TrainerProfileSource source = source();
        TrainerProfileDetail expected = detail();
        when(staffDirectory.findActiveAssignedByEmployeeCode(
                STAFF.employeeCode(),
                BRANCH.id(),
                PT_ROLE.id()
        )).thenReturn(Optional.of(STAFF));
        when(readPort.findTrainerByStaffId(STAFF.id())).thenReturn(Optional.empty());
        when(writePort.insertTrainer(any()))
                .thenReturn(new WritePtPort.InsertedTrainerProfile(source.id(), source.code()));
        when(readPort.findTrainerByCode(source.code())).thenReturn(Optional.of(source));
        when(assembler.toDetail(source)).thenReturn(expected);

        TrainerProfileDetail created = service.create(command);

        assertSame(expected, created);
        verify(writePort).insertTrainer(any());
    }

    @Test
    void rejectsProfileWhenStaffHasNoActivePtAssignmentAtTheBranch() {
        when(staffDirectory.findActiveAssignedByEmployeeCode(
                STAFF.employeeCode(),
                BRANCH.id(),
                PT_ROLE.id()
        )).thenReturn(Optional.empty());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.create(createCommand())
        );

        assertEquals(
                "Staff is not active with PERSONAL_TRAINER assignment at branch: STF-PT-01",
                exception.getMessage()
        );
        verify(writePort, never()).insertTrainer(any());
    }

    @Test
    void requiresCurrentPtAssignmentWhenReactivatingProfile() {
        ReadPtPort.TrainerProfileSource source = source();
        when(readPort.findTrainerByCode(source.code())).thenReturn(Optional.of(source));
        when(staffDirectory.findRefById(source.staffId())).thenReturn(Optional.of(STAFF));
        when(staffDirectory.findActiveAssignedByEmployeeCode(
                STAFF.employeeCode(),
                BRANCH.id(),
                PT_ROLE.id()
        )).thenReturn(Optional.empty());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.update(UpdateTrainerProfileCommand.from(
                        source.code(),
                        source.trainerTierCode(),
                        source.specialties(),
                        source.pricePerSession(),
                        source.currency(),
                        "ACTIVE",
                        "subject"
                ))
        );

        assertEquals(
                "Staff is not active with PERSONAL_TRAINER assignment at branch: STF-PT-01",
                exception.getMessage()
        );
        verify(writePort, never()).updateTrainer(any());
    }

    private static CreateTrainerProfileCommand createCommand() {
        return CreateTrainerProfileCommand.from(
                STAFF.employeeCode(),
                BRANCH.code(),
                TIER.code(),
                "Strength",
                new BigDecimal("500000"),
                "VND",
                "subject"
        );
    }

    private static ReadPtPort.TrainerProfileSource source() {
        return new ReadPtPort.TrainerProfileSource(
                10L,
                "PTR-000001",
                STAFF.id(),
                BRANCH.id(),
                TIER.id(),
                TIER.code(),
                TIER.name(),
                "Strength",
                new BigDecimal("500000"),
                "VND",
                TrainerProfileStatus.ACTIVE,
                NOW,
                NOW
        );
    }

    private static TrainerProfileDetail detail() {
        return new TrainerProfileDetail(
                "PTR-000001",
                STAFF.employeeCode(),
                STAFF.fullName(),
                BRANCH.code(),
                BRANCH.name(),
                TIER.code(),
                TIER.name(),
                "Strength",
                new BigDecimal("500000"),
                "VND",
                TrainerProfileStatus.ACTIVE,
                NOW,
                NOW
        );
    }
}
