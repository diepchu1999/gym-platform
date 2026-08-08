package com.gym.inventory.application.port.in;

import com.gym.inventory.application.command.CreateProductPartnerCommand;
import com.gym.inventory.application.view.ProductPartnerDetail;

@FunctionalInterface
public interface ManageProductPartnerUseCase {
    ProductPartnerDetail create(CreateProductPartnerCommand command);
}
