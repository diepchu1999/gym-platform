package com.gym.groupclass.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.view.ClassSessionDetail;
import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ClassSessionDetailAssemblerTests {
    @Test
    void resolvesExternalReferencesInThreeBatchCalls() {
        BranchDirectory branches = mock(BranchDirectory.class);
        BranchRoomDirectory rooms = mock(BranchRoomDirectory.class);
        StaffDirectory staff = mock(StaffDirectory.class);
        ClassSessionDetailAssembler assembler = new ClassSessionDetailAssembler(
                branches,
                rooms,
                staff
        );
        when(branches.findRefsByIds(anyCollection())).thenReturn(List.of(
                new BranchRef(2L, "HCM-Q1", "District 1", true)
        ));
        when(rooms.findRoomRefsByIds(anyCollection())).thenReturn(List.of(
                new BranchRoomRef(
                        3L,
                        2L,
                        "HCM-Q1",
                        "ROOM-01",
                        "Class Room 1",
                        "CLASS_ROOM",
                        "AVAILABLE",
                        30
                )
        ));
        when(staff.findRefsByIds(anyCollection())).thenReturn(List.of(
                new StaffRef(4L, "STF-001", "Instructor")
        ));

        List<ClassSessionDetail> details = assembler.toDetails(List.of(
                source(10L, "GCS-000001"),
                source(11L, "GCS-000002")
        ));

        assertEquals(2, details.size());
        assertEquals("HCM-Q1", details.getFirst().branchCode());
        assertEquals("ROOM-01", details.getFirst().roomCode());
        assertEquals("STF-001", details.getFirst().instructorEmployeeCode());
        verify(branches, times(1)).findRefsByIds(anyCollection());
        verify(rooms, times(1)).findRoomRefsByIds(anyCollection());
        verify(staff, times(1)).findRefsByIds(anyCollection());
    }

    private static ReadGroupClassPort.ClassSessionSource source(long id, String code) {
        return new ReadGroupClassPort.ClassSessionSource(
                id,
                code,
                1L,
                "GCT-000001",
                "Yoga",
                2L,
                3L,
                4L,
                OffsetDateTime.parse("2026-08-10T10:00:00+07:00"),
                OffsetDateTime.parse("2026-08-10T11:00:00+07:00"),
                20,
                0,
                ClassSessionStatus.SCHEDULED,
                OffsetDateTime.parse("2026-08-06T10:00:00+07:00"),
                OffsetDateTime.parse("2026-08-06T10:00:00+07:00")
        );
    }
}
