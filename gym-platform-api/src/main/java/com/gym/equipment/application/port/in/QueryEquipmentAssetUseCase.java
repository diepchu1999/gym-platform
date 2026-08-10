package com.gym.equipment.application.port.in;

import com.gym.equipment.application.query.GetEquipmentResourceQuery;
import com.gym.equipment.application.query.SearchEquipmentAssetsQuery;
import com.gym.equipment.application.view.EquipmentAssetDetail;
import com.gym.shared.api.PageResponse;

public interface QueryEquipmentAssetUseCase {
    EquipmentAssetDetail get(GetEquipmentResourceQuery query);

    PageResponse<EquipmentAssetDetail> search(SearchEquipmentAssetsQuery query);
}
