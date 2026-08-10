package com.gym.inventory.application.port.in;

import com.gym.inventory.application.command.CreateProductCommand;
import com.gym.inventory.application.view.ProductDetail;

@FunctionalInterface
public interface ManageProductUseCase {
    ProductDetail create(CreateProductCommand command);
}
