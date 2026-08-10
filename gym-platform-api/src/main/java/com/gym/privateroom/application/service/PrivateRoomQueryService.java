package com.gym.privateroom.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.privateroom.application.port.in.GetPrivateRoomCalendarUseCase;
import com.gym.privateroom.application.port.in.GetPrivateRoomUseCase;
import com.gym.privateroom.application.port.in.SearchPrivateRoomsUseCase;
import com.gym.privateroom.application.port.out.ReadPrivateRoomPort;
import com.gym.privateroom.application.query.GetPrivateRoomCalendarQuery;
import com.gym.privateroom.application.query.GetPrivateRoomQuery;
import com.gym.privateroom.application.query.SearchPrivateRoomsQuery;
import com.gym.privateroom.application.view.PrivateRoomCalendarItem;
import com.gym.privateroom.application.view.PrivateRoomDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class PrivateRoomQueryService implements GetPrivateRoomUseCase,
        SearchPrivateRoomsUseCase,
        GetPrivateRoomCalendarUseCase {
    private static final String PRIVATE_ROOM_TYPE = "PRIVATE_ROOM";

    private final ReadPrivateRoomPort readPort;
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory branchRoomDirectory;
    private final BookingDirectory bookingDirectory;
    private final BranchAuthorizationService authorizationService;

    PrivateRoomQueryService(
            ReadPrivateRoomPort readPort,
            BranchDirectory branchDirectory,
            BranchRoomDirectory branchRoomDirectory,
            BookingDirectory bookingDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.readPort = readPort;
        this.branchDirectory = branchDirectory;
        this.branchRoomDirectory = branchRoomDirectory;
        this.bookingDirectory = bookingDirectory;
        this.authorizationService = authorizationService;
    }

    @Override
    @Transactional(readOnly = true)
    public PrivateRoomDetail handle(GetPrivateRoomQuery query) {
        ReadPrivateRoomPort.PrivateRoomSource room = requireRoom(query.privateRoomCode());
        BranchRef branch = requireBranch(room);
        requireView(query.keycloakUserId(), branch);
        return PrivateRoomAssembler.toDetail(room, branch, requirePhysicalRoom(room));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PrivateRoomDetail> handle(SearchPrivateRoomsQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + query.branchCode()
                ));
        requireView(query.keycloakUserId(), branch);
        PageResponse<ReadPrivateRoomPort.PrivateRoomSource> page = readPort.search(
                new ReadPrivateRoomPort.SearchCriteria(
                        branch.id(),
                        query.keyword(),
                        query.status(),
                        query.pageIndex(),
                        query.size()
                )
        );
        Map<Long, BranchRoomRef> physicalRooms = physicalRooms(
                page.items().stream()
                        .map(ReadPrivateRoomPort.PrivateRoomSource::branchRoomId)
                        .toList()
        );
        return PageResponse.of(
                page.items().stream()
                        .map(room -> PrivateRoomAssembler.toDetail(
                                room,
                                branch,
                                requirePhysicalRoom(room, physicalRooms)
                        ))
                        .toList(),
                page.total(),
                page.page(),
                page.size(),
                page.totalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrivateRoomCalendarItem> handle(GetPrivateRoomCalendarQuery query) {
        ReadPrivateRoomPort.PrivateRoomSource room = requireRoom(query.privateRoomCode());
        BranchRef branch = requireBranch(room);
        requireView(query.keycloakUserId(), branch);
        return bookingDirectory.findSchedulesForResource(
                        branch.id(),
                        PRIVATE_ROOM_TYPE,
                        PRIVATE_ROOM_TYPE,
                        room.id(),
                        query.fromTime(),
                        query.toTime()
                )
                .stream()
                .map(booking -> new PrivateRoomCalendarItem(
                        booking.code(),
                        booking.status(),
                        booking.startTime(),
                        booking.endTime()
                ))
                .toList();
    }

    private void requireView(String keycloakUserId, BranchRef branch) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branch.code(),
                SecurityPermission.PRIVATE_ROOM_VIEW
        );
    }

    private ReadPrivateRoomPort.PrivateRoomSource requireRoom(String code) {
        return readPort.findByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Private room not found: " + code
                ));
    }

    private BranchRef requireBranch(ReadPrivateRoomPort.PrivateRoomSource room) {
        return branchDirectory.findRefById(room.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Private-room branch no longer exists: " + room.code()
                ));
    }

    private BranchRoomRef requirePhysicalRoom(ReadPrivateRoomPort.PrivateRoomSource room) {
        return requirePhysicalRoom(
                room,
                physicalRooms(List.of(room.branchRoomId()))
        );
    }

    private static BranchRoomRef requirePhysicalRoom(
            ReadPrivateRoomPort.PrivateRoomSource room,
            Map<Long, BranchRoomRef> physicalRooms
    ) {
        BranchRoomRef physicalRoom = physicalRooms.get(room.branchRoomId());
        if (physicalRoom == null) {
            throw DomainException.conflict(
                    "Physical room no longer exists for private room: " + room.code()
            );
        }
        return physicalRoom;
    }

    private Map<Long, BranchRoomRef> physicalRooms(Collection<Long> ids) {
        return branchRoomDirectory.findRoomRefsByIds(ids).stream()
                .collect(Collectors.toMap(BranchRoomRef::id, Function.identity()));
    }
}
