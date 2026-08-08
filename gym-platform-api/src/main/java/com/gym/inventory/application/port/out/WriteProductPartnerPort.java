package com.gym.inventory.application.port.out;

import com.gym.inventory.domain.ProductPartnerType;

public interface WriteProductPartnerPort {
    InsertedPartner createPartner(NewPartner partner);

    record NewPartner(
            String name,
            ProductPartnerType type,
            String contact
    ) {
    }

    record InsertedPartner(long id, String code) {
    }
}
