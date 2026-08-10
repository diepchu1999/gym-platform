package com.gym.equipment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomRef;
import com.gym.equipment.application.port.in.QueryEquipmentAssetUseCase;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.query.GetEquipmentResourceQuery;
import com.gym.equipment.application.query.SearchEquipmentAssetsQuery;
import com.gym.equipment.application.view.EquipmentAssetDetail;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class EquipmentAssetQueryService implements QueryEquipmentAssetUseCase {
    private final ReadEquipmentPort readPort;
    private final EquipmentAccess access;
    private final EquipmentViewAssembler assembler;

    EquipmentAssetQueryService(
            ReadEquipmentPort readPort,
            EquipmentAccess access,
            EquipmentViewAssembler assembler
    ) {
        this.readPort = readPort;
        this.access = access;
        this.assembler = assembler;
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentAssetDetail get(GetEquipmentResourceQuery query) {
        ReadEquipmentPort.EquipmentAssetSource asset = requireAsset(query.code());
        BranchRef branch = access.requireBranchById(asset.branchId());
        access.requireView(query.keycloakUserId(), branch.code());
        return assembler.assets(List.of(asset)).getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EquipmentAssetDetail> search(
            SearchEquipmentAssetsQuery query
    ) {
        BranchRef branch = access.requireView(
                query.keycloakUserId(),
                query.branchCode()
        );
        BranchRoomRef room = access.requireRoom(branch, query.roomCode());
        PageResponse<ReadEquipmentPort.EquipmentAssetSource> source =
                readPort.searchAssets(new ReadEquipmentPort.AssetSearchCriteria(
                        branch.id(),
                        query.keyword(),
                        query.category(),
                        query.status(),
                        room == null ? null : room.id(),
                        query.pageIndex(),
                        query.size()
                ));
        return PageResponse.of(
                assembler.assets(source.items()),
                source.total(),
                source.page(),
                source.size(),
                source.totalPages(),
                source.hasNext(),
                source.hasPrevious()
        );
    }

    private ReadEquipmentPort.EquipmentAssetSource requireAsset(String assetCode) {
        return readPort.findAssetByCode(assetCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Equipment asset not found: " + assetCode
                ));
    }
}
