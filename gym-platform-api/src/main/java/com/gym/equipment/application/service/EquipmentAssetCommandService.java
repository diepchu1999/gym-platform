package com.gym.equipment.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.branch.api.BranchRoomRef;
import com.gym.equipment.application.command.ChangeEquipmentStatusCommand;
import com.gym.equipment.application.command.CreateEquipmentAssetCommand;
import com.gym.equipment.application.command.UpdateEquipmentAssetCommand;
import com.gym.equipment.application.port.in.ManageEquipmentAssetUseCase;
import com.gym.equipment.application.port.out.ReadEquipmentPort;
import com.gym.equipment.application.port.out.WriteEquipmentPort;
import com.gym.equipment.application.view.EquipmentAssetDetail;
import com.gym.equipment.domain.EquipmentStatusPolicy;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
class EquipmentAssetCommandService implements ManageEquipmentAssetUseCase {
    private final ReadEquipmentPort readPort;
    private final WriteEquipmentPort writePort;
    private final EquipmentAccess access;
    private final EquipmentViewAssembler assembler;
    private final MaintenanceActivityRecorder activityRecorder;

    EquipmentAssetCommandService(
            ReadEquipmentPort readPort,
            WriteEquipmentPort writePort,
            EquipmentAccess access,
            EquipmentViewAssembler assembler,
            MaintenanceActivityRecorder activityRecorder
    ) {
        this.readPort = readPort;
        this.writePort = writePort;
        this.access = access;
        this.assembler = assembler;
        this.activityRecorder = activityRecorder;
    }

    @Override
    @Transactional
    public EquipmentAssetDetail create(CreateEquipmentAssetCommand command) {
        EquipmentAccess.ManagedBranch managed = access.requireManage(
                command.keycloakUserId(),
                command.branchCode()
        );
        BranchRoomRef room = access.requireRoom(managed.branch(), command.roomCode());
        WriteEquipmentPort.InsertedResource inserted = writePort.createAsset(
                new WriteEquipmentPort.NewEquipmentAsset(
                        command.name(),
                        command.category(),
                        managed.branch().id(),
                        room == null ? null : room.id(),
                        command.area(),
                        command.purchaseDate(),
                        command.supplier(),
                        command.nextMaintenanceDate(),
                        command.qrCode()
                )
        );
        activityRecorder.record(
                inserted.id(),
                inserted.code(),
                null,
                null,
                "ASSET_CREATED",
                null,
                null,
                managed.actor()
        );
        return reload(inserted.code());
    }

    @Override
    @Transactional
    public EquipmentAssetDetail update(UpdateEquipmentAssetCommand command) {
        ReadEquipmentPort.EquipmentAssetSource asset = requireAsset(command.assetCode());
        EquipmentAccess.ManagedBranch managed = requireManage(
                command.keycloakUserId(),
                asset
        );
        BranchRoomRef room = access.requireRoom(managed.branch(), command.roomCode());
        if (writePort.updateAsset(new WriteEquipmentPort.EquipmentAssetUpdate(
                asset.assetCode(),
                command.name(),
                command.category(),
                room == null ? null : room.id(),
                command.area(),
                command.purchaseDate(),
                command.supplier(),
                command.nextMaintenanceDate(),
                command.qrCode()
        )) == 0) {
            throw concurrentlyModified(asset.assetCode());
        }
        activityRecorder.record(
                asset.id(),
                asset.assetCode(),
                null,
                null,
                "ASSET_UPDATED",
                null,
                null,
                managed.actor()
        );
        return reload(asset.assetCode());
    }

    @Override
    @Transactional
    public EquipmentAssetDetail changeStatus(ChangeEquipmentStatusCommand command) {
        ReadEquipmentPort.EquipmentAssetSource asset = requireAsset(command.assetCode());
        EquipmentAccess.ManagedBranch managed = requireManage(
                command.keycloakUserId(),
                asset
        );
        EquipmentStatusPolicy.requireManualTransition(
                asset.status(),
                command.targetStatus()
        );
        if (writePort.changeOperationalStatus(
                asset.assetCode(),
                asset.status(),
                command.targetStatus()
        ) == 0) {
            throw concurrentlyModified(asset.assetCode());
        }
        activityRecorder.record(
                asset.id(),
                asset.assetCode(),
                null,
                null,
                "ASSET_STATUS_CHANGED",
                command.note(),
                null,
                managed.actor()
        );
        return reload(asset.assetCode());
    }

    private EquipmentAccess.ManagedBranch requireManage(
            String keycloakUserId,
            ReadEquipmentPort.EquipmentAssetSource asset
    ) {
        BranchRef branch = access.requireBranchById(asset.branchId());
        return access.requireManage(keycloakUserId, branch.code());
    }

    private EquipmentAssetDetail reload(String assetCode) {
        return assembler.assets(List.of(requireAsset(assetCode))).getFirst();
    }

    private ReadEquipmentPort.EquipmentAssetSource requireAsset(String assetCode) {
        return readPort.findAssetByCode(assetCode)
                .orElseThrow(() -> DomainException.notFound(
                        "Equipment asset not found: " + assetCode
                ));
    }

    private static DomainException concurrentlyModified(String assetCode) {
        return DomainException.conflict(
                "Equipment asset was concurrently modified: " + assetCode
        );
    }
}
