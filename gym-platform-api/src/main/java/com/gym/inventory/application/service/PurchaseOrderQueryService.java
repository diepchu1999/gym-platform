package com.gym.inventory.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.in.QueryPurchaseOrderUseCase;
import com.gym.inventory.application.port.out.ReadPurchaseOrderPort;
import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchPurchaseOrdersQuery;
import com.gym.inventory.application.view.PurchaseOrderDetail;
import com.gym.inventory.application.view.PurchaseOrderListItem;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PurchaseOrderQueryService implements QueryPurchaseOrderUseCase {
    private final ReadPurchaseOrderPort readPort;
    private final InventoryAccess access;

    PurchaseOrderQueryService(ReadPurchaseOrderPort readPort, InventoryAccess access) {
        this.readPort = readPort;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseOrderDetail get(GetInventoryResourceQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        ReadPurchaseOrderPort.PurchaseOrderSource order = readPort
                .findPurchaseOrderByCode(query.resourceCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Purchase order not found: " + query.resourceCode()
                ));
        if (order.branchId() != branch.id()) {
            throw DomainException.notFound(
                    "Purchase order not found at branch " + branch.code()
                            + ": " + query.resourceCode()
            );
        }
        return InventoryAssemblers.purchaseOrder(
                order,
                readPort.listItems(order.id()),
                branch
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderListItem> search(SearchPurchaseOrdersQuery query) {
        BranchRef branch = access.requireView(query.keycloakUserId(), query.branchCode());
        return readPort.search(new ReadPurchaseOrderPort.SearchCriteria(
                branch.id(),
                query.keyword(),
                query.status(),
                query.partnerCode(),
                query.pageIndex(),
                query.size()
        )).map(source -> InventoryAssemblers.purchaseOrderListItem(source, branch));
    }
}
