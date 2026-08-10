package com.gym.inventory.application.port.in;

import com.gym.inventory.application.command.CreatePurchaseOrderCommand;
import com.gym.inventory.application.command.PurchaseOrderActionCommand;
import com.gym.inventory.application.command.ReceivePurchaseOrderCommand;
import com.gym.inventory.application.view.PurchaseOrderDetail;

public interface ManagePurchaseOrderUseCase {
    PurchaseOrderDetail create(CreatePurchaseOrderCommand command);

    PurchaseOrderDetail order(PurchaseOrderActionCommand command);

    PurchaseOrderDetail receive(ReceivePurchaseOrderCommand command);
}
