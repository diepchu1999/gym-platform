package com.gym.inventory.application.service;

import com.gym.inventory.api.InventoryProductDirectory;
import com.gym.inventory.api.InventoryProductRef;
import com.gym.inventory.application.port.in.QueryProductUseCase;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchProductsQuery;
import com.gym.inventory.application.view.ProductDetail;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
class ProductQueryService implements QueryProductUseCase, InventoryProductDirectory {
    private final ReadProductPort readPort;
    private final InventoryAccess access;

    ProductQueryService(ReadProductPort readPort, InventoryAccess access) {
        this.readPort = readPort;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDetail get(GetInventoryResourceQuery query) {
        access.requireView(query.keycloakUserId(), query.branchCode());
        return InventoryAssemblers.product(readPort.findBySku(query.resourceCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Product not found: " + query.resourceCode()
                )));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ProductDetail> search(SearchProductsQuery query) {
        access.requireView(query.keycloakUserId(), query.branchCode());
        return readPort.search(new ReadProductPort.SearchCriteria(
                query.keyword(),
                query.productType(),
                query.active(),
                query.trackBatch(),
                query.pageIndex(),
                query.size()
        )).map(InventoryAssemblers::product);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryProductRef> findRefsByIds(Collection<Long> productIds) {
        return readPort.findByIds(productIds).stream()
                .map(product -> new InventoryProductRef(
                        product.id(), product.sku(), product.name()
                ))
                .toList();
    }
}
