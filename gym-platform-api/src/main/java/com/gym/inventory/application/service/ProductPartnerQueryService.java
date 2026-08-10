package com.gym.inventory.application.service;

import com.gym.inventory.application.port.in.QueryProductPartnerUseCase;
import com.gym.inventory.application.port.out.ReadProductPartnerPort;
import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchProductPartnersQuery;
import com.gym.inventory.application.view.ProductPartnerDetail;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProductPartnerQueryService implements QueryProductPartnerUseCase {
    private final ReadProductPartnerPort readPort;
    private final InventoryAccess access;

    ProductPartnerQueryService(ReadProductPartnerPort readPort, InventoryAccess access) {
        this.readPort = readPort;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductPartnerDetail get(GetInventoryResourceQuery query) {
        access.requireView(query.keycloakUserId(), query.branchCode());
        return InventoryAssemblers.partner(readPort.findPartnerByCode(query.resourceCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Product partner not found: " + query.resourceCode()
                )));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductPartnerDetail> search(SearchProductPartnersQuery query) {
        access.requireView(query.keycloakUserId(), query.branchCode());
        return readPort.search(new ReadProductPartnerPort.SearchCriteria(
                query.keyword(),
                query.type(),
                query.active(),
                query.pageIndex(),
                query.size()
        )).map(InventoryAssemblers::partner);
    }
}
