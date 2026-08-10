package com.gym.groupclass.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.groupclass.application.port.out.ReadGroupClassPort;
import com.gym.groupclass.application.view.ClassSessionDetail;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class ClassSessionDetailAssembler {
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory roomDirectory;
    private final StaffDirectory staffDirectory;

    ClassSessionDetailAssembler(
            BranchDirectory branchDirectory,
            BranchRoomDirectory roomDirectory,
            StaffDirectory staffDirectory
    ) {
        this.branchDirectory = branchDirectory;
        this.roomDirectory = roomDirectory;
        this.staffDirectory = staffDirectory;
    }

    ClassSessionDetail toDetail(ReadGroupClassPort.ClassSessionSource source) {
        return toDetails(List.of(source)).getFirst();
    }

    List<ClassSessionDetail> toDetails(List<ReadGroupClassPort.ClassSessionSource> sources) {
        if (sources.isEmpty()) {
            return List.of();
        }
        Map<Long, BranchRef> branches = branchDirectory.findRefsByIds(ids(sources, Reference.BRANCH))
                .stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));
        Map<Long, BranchRoomRef> rooms = roomDirectory.findRoomRefsByIds(
                        ids(sources, Reference.ROOM)
                )
                .stream()
                .collect(Collectors.toMap(BranchRoomRef::id, Function.identity()));
        Map<Long, StaffRef> instructors = staffDirectory.findRefsByIds(
                        ids(sources, Reference.INSTRUCTOR)
                )
                .stream()
                .collect(Collectors.toMap(StaffRef::id, Function.identity()));

        return sources.stream()
                .map(source -> toDetail(source, branches, rooms, instructors))
                .toList();
    }

    private static Set<Long> ids(
            List<ReadGroupClassPort.ClassSessionSource> sources,
            Reference reference
    ) {
        return sources.stream()
                .map(source -> switch (reference) {
                    case BRANCH -> source.branchId();
                    case ROOM -> source.roomId();
                    case INSTRUCTOR -> source.instructorId();
                })
                .collect(Collectors.toSet());
    }

    private static ClassSessionDetail toDetail(
            ReadGroupClassPort.ClassSessionSource source,
            Map<Long, BranchRef> branches,
            Map<Long, BranchRoomRef> rooms,
            Map<Long, StaffRef> instructors
    ) {
        BranchRef branch = requireRef(branches, source.branchId(), "branch", source.code());
        BranchRoomRef room = requireRef(rooms, source.roomId(), "room", source.code());
        StaffRef instructor = requireRef(
                instructors,
                source.instructorId(),
                "instructor",
                source.code()
        );
        return new ClassSessionDetail(
                source.code(),
                source.classTypeCode(),
                source.classTypeName(),
                branch.code(),
                branch.name(),
                room.code(),
                room.name(),
                instructor.employeeCode(),
                instructor.fullName(),
                source.startTime(),
                source.endTime(),
                source.capacity(),
                source.bookedCount(),
                source.status(),
                source.createdAt(),
                source.updatedAt()
        );
    }

    private static <T> T requireRef(
            Map<Long, T> refs,
            long id,
            String type,
            String sessionCode
    ) {
        T ref = refs.get(id);
        if (ref == null) {
            throw DomainException.conflict(
                    "Class session " + sessionCode + " references a missing " + type
            );
        }
        return ref;
    }

    private enum Reference {
        BRANCH,
        ROOM,
        INSTRUCTOR
    }
}
