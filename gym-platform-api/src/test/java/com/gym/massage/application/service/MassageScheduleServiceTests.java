package com.gym.massage.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.identity.api.RoleDirectory;
import com.gym.identity.api.RoleRef;
import com.gym.massage.application.command.ReplaceMassageStaffAvailabilityCommand;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.port.out.WriteMassagePort;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MassageScheduleServiceTests {
    @Test
    void serializesReplacementBeforeDeletingThePreviousSchedule() {
        BranchRef branch = new BranchRef(2L, "HCM-Q1", "District 1", true);
        RoleRef role = new RoleRef(3L, "MASSAGE_STAFF", "Massage Staff", "BRANCH");
        StaffRef staff = new StaffRef(4L, "STF-004", "Massage Staff");
        ReadMassagePort readPort = mock(ReadMassagePort.class);
        WriteMassagePort writePort = mock(WriteMassagePort.class);
        BranchDirectory branchDirectory = mock(BranchDirectory.class);
        StaffDirectory staffDirectory = mock(StaffDirectory.class);
        RoleDirectory roleDirectory = mock(RoleDirectory.class);

        when(branchDirectory.findRefByCode(branch.code())).thenReturn(Optional.of(branch));
        when(roleDirectory.findRefByCode(role.code())).thenReturn(Optional.of(role));
        when(staffDirectory.findActiveAssignedByEmployeeCode(
                staff.employeeCode(),
                branch.id(),
                role.id()
        )).thenReturn(Optional.of(staff));
        when(readPort.listStaffAvailability(staff.id(), branch.id()))
                .thenReturn(List.of());

        MassageScheduleService service = new MassageScheduleService(
                readPort,
                writePort,
                mock(BookingDirectory.class),
                branchDirectory,
                staffDirectory,
                roleDirectory,
                mock(BranchAuthorizationService.class),
                mock(OutboxRecorder.class),
                Clock.fixed(Instant.parse("2026-08-08T03:00:00Z"), ZoneOffset.UTC)
        );
        ReplaceMassageStaffAvailabilityCommand command =
                ReplaceMassageStaffAvailabilityCommand.from(
                        staff.employeeCode(),
                        branch.code(),
                        List.of(new ReplaceMassageStaffAvailabilityCommand.AvailabilityInput(
                                1,
                                "09:00",
                                "17:00"
                        )),
                        "00000000-0000-0000-0000-000000000001"
                );

        service.replace(command);

        InOrder order = inOrder(writePort);
        order.verify(writePort).lockAvailabilitySchedule(staff.id(), branch.id());
        order.verify(writePort).replaceStaffAvailability(
                staff.id(),
                branch.id(),
                command.availability()
        );
    }
}
