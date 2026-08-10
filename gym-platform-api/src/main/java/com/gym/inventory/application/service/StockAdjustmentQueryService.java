package com.gym.inventory.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.in.QueryStockAdjustmentUseCase;
import com.gym.inventory.application.port.out.ReadStockAdjustmentPort;
import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchStockAdjustmentsQuery;
import com.gym.inventory.application.view.StockAdjustmentDetail;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class StockAdjustmentQueryService implements QueryStockAdjustmentUseCase {
    private final ReadStockAdjustmentPort readPort;
    private final StaffDirectory staffDirectory;
    private final InventoryAccess access;

    StockAdjustmentQueryService(
            ReadStockAdjustmentPort readPort,
            StaffDirectory staffDirectory,
            InventoryAccess access
    ) {
        this.readPort = readPort;
        this.staffDirectory = staffDirectory;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public StockAdjustmentDetail get(GetInventoryResourceQuery query) {
        BranchRef branch = access.requireView(
                query.keycloakUserId(), query.branchCode()
        );
        ReadStockAdjustmentPort.StockAdjustmentSource source = readPort
                .findAdjustmentByCode(query.resourceCode())
                .orElseThrow(() -> DomainException.notFound(
                        "Stock adjustment not found: " + query.resourceCode()
                ));
        if (source.branchId() != branch.id()) {
            throw DomainException.notFound(
                    "Stock adjustment not found in branch: " + query.resourceCode()
            );
        }
        StaffRef actor = staffDirectory.findRefById(source.createdBy()).orElse(null);
        return InventoryAssemblers.adjustment(source, branch, actor);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockAdjustmentDetail> search(
            SearchStockAdjustmentsQuery query
    ) {
        BranchRef branch = access.requireView(
                query.keycloakUserId(), query.branchCode()
        );
        PageResponse<ReadStockAdjustmentPort.StockAdjustmentSource> page =
                readPort.search(new ReadStockAdjustmentPort.SearchCriteria(
                        branch.id(),
                        query.productSku(),
                        query.pageIndex(),
                        query.size()
                ));
        Map<Long, StaffRef> actors = staffDirectory.findRefsByIds(
                        page.items().stream()
                                .map(ReadStockAdjustmentPort.StockAdjustmentSource::createdBy)
                                .filter(Objects::nonNull)
                                .distinct()
                                .toList()
                ).stream()
                .collect(Collectors.toMap(StaffRef::id, Function.identity()));
        return page.map(source -> InventoryAssemblers.adjustment(
                source,
                branch,
                actors.get(source.createdBy())
        ));
    }
}
