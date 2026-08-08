package com.gym.inventory.application.port.in;

import com.gym.inventory.application.command.CreateStockTransferCommand;
import com.gym.inventory.application.command.StockTransferActionCommand;
import com.gym.inventory.application.view.StockTransferDetail;

public interface ManageStockTransferUseCase {
    StockTransferDetail create(CreateStockTransferCommand command);

    StockTransferDetail dispatch(StockTransferActionCommand command);

    StockTransferDetail complete(StockTransferActionCommand command);

    StockTransferDetail cancel(StockTransferActionCommand command);
}
