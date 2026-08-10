package com.gym.equipment.application.port.in;

import com.gym.equipment.application.command.ChangeEquipmentStatusCommand;
import com.gym.equipment.application.command.CreateEquipmentAssetCommand;
import com.gym.equipment.application.command.UpdateEquipmentAssetCommand;
import com.gym.equipment.application.view.EquipmentAssetDetail;

public interface ManageEquipmentAssetUseCase {
    EquipmentAssetDetail create(CreateEquipmentAssetCommand command);

    EquipmentAssetDetail update(UpdateEquipmentAssetCommand command);

    EquipmentAssetDetail changeStatus(ChangeEquipmentStatusCommand command);
}
