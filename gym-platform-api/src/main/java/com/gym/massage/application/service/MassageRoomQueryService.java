package com.gym.massage.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomDirectory;
import com.gym.branch.api.BranchRoomRef;
import com.gym.massage.application.port.in.QueryMassageRoomUseCase;
import com.gym.massage.application.port.out.ReadMassagePort;
import com.gym.massage.application.query.GetMassageRoomQuery;
import com.gym.massage.application.query.SearchMassageRoomsQuery;
import com.gym.massage.application.view.MassageRoomDetail;
import com.gym.security.api.BranchAuthorizationService;
import com.gym.security.api.SecurityPermission;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class MassageRoomQueryService implements QueryMassageRoomUseCase {
    private final ReadMassagePort readPort;
    private final BranchDirectory branchDirectory;
    private final BranchRoomDirectory branchRoomDirectory;
    private final BranchAuthorizationService authorizationService;

    MassageRoomQueryService(
            ReadMassagePort readPort,
            BranchDirectory branchDirectory,
            BranchRoomDirectory branchRoomDirectory,
            BranchAuthorizationService authorizationService
    ) {
        this.readPort = readPort;
        this.branchDirectory = branchDirectory;
        this.branchRoomDirectory = branchRoomDirectory;
        this.authorizationService = authorizationService;
    }

    @Override
    @Transactional(readOnly = true)
    public MassageRoomDetail get(GetMassageRoomQuery query) {
        ReadMassagePort.MassageRoomSource room = requireRoom(query.roomCode());
        BranchRef branch = requireBranch(room);
        requireView(query.keycloakUserId(), branch.code());
        return MassageAssemblers.room(
                room,
                branch,
                requirePhysicalRoom(room, physicalRooms(java.util.List.of(room.branchRoomId())))
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MassageRoomDetail> search(SearchMassageRoomsQuery query) {
        BranchRef branch = branchDirectory.findRefByCode(query.branchCode())
                .orElseThrow(() -> DomainException.validation(
                        "branchCode not found: " + query.branchCode()
                ));
        requireView(query.keycloakUserId(), branch.code());
        PageResponse<ReadMassagePort.MassageRoomSource> page = readPort.searchRooms(
                new ReadMassagePort.RoomSearchCriteria(
                        branch.id(),
                        query.keyword(),
                        query.status(),
                        query.pageIndex(),
                        query.size()
                )
        );
        Map<Long, BranchRoomRef> rooms = physicalRooms(page.items().stream()
                .map(ReadMassagePort.MassageRoomSource::branchRoomId)
                .toList());
        return page.map(room -> MassageAssemblers.room(
                room,
                branch,
                requirePhysicalRoom(room, rooms)
        ));
    }

    private void requireView(String keycloakUserId, String branchCode) {
        authorizationService.requireBranchPermission(
                keycloakUserId,
                branchCode,
                SecurityPermission.MASSAGE_VIEW
        );
    }

    private ReadMassagePort.MassageRoomSource requireRoom(String code) {
        return readPort.findRoomByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Massage room not found: " + code
                ));
    }

    private BranchRef requireBranch(ReadMassagePort.MassageRoomSource room) {
        return branchDirectory.findRefById(room.branchId())
                .orElseThrow(() -> DomainException.conflict(
                        "Massage-room branch no longer exists: " + room.code()
                ));
    }

    private Map<Long, BranchRoomRef> physicalRooms(Collection<Long> ids) {
        return branchRoomDirectory.findRoomRefsByIds(ids).stream()
                .collect(Collectors.toMap(BranchRoomRef::id, Function.identity()));
    }

    private static BranchRoomRef requirePhysicalRoom(
            ReadMassagePort.MassageRoomSource room,
            Map<Long, BranchRoomRef> physicalRooms
    ) {
        BranchRoomRef physicalRoom = physicalRooms.get(room.branchRoomId());
        if (physicalRoom == null) {
            throw DomainException.conflict(
                    "Physical room no longer exists for massage room: " + room.code()
            );
        }
        return physicalRoom;
    }
}
