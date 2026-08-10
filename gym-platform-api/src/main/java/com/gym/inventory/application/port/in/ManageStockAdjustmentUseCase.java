package com.gym.inventory.application.port.in;

import com.gym.inventory.application.command.CreateStockAdjustmentCommand;
import com.gym.inventory.application.view.StockAdjustmentDetail;

public interface ManageStockAdjustmentUseCase {
    StockAdjustmentDetail create(CreateStockAdjustmentCommand command);
}
