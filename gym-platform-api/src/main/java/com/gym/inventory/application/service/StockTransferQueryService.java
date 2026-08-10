package com.gym.inventory.application.service;

import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.in.QueryStockTransferUseCase;
import com.gym.inventory.application.port.out.ReadStockTransferPort;
import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchStockTransfersQuery;
import com.gym.inventory.application.view.StockTransferDetail;
import com.gym.inventory.application.view.StockTransferListItem;
import com.gym.shared.api.PageResponse;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Service
class StockTransferQueryService implements QueryStockTransferUseCase {
    private final ReadStockTransferPort readPort;
    private final StaffDirectory staffDirectory;
    private final InventoryAccess access;

    StockTransferQueryService(
            ReadStockTransferPort readPort,
            StaffDirectory staffDirectory,
            InventoryAccess access
    ) {
        this.readPort = readPort;
        this.staffDirectory = staffDirectory;
        this.access = access;
    }

    @Override
    @Transactional(readOnly = true)
    public StockTransferDetail get(GetInventoryResourceQuery query) {
        BranchRef authorized = access.requireView(
                query.keycloakUserId(), query.branchCode()
        );
        ReadStockTransferPort.StockTransferSource source = requireTransfer(
                query.resourceCode()
        );
        requireParticipatingBranch(source, authorized);
        BranchRef from = access.requireBranchById(source.fromBranchId());
        BranchRef to = access.requireBranchById(source.toBranchId());
        StaffRef actor = staffDirectory.findRefById(source.createdBy()).orElse(null);
        return InventoryAssemblers.transfer(
                source,
                readPort.listBatches(source.id()),
                from,
                to,
                actor
        );
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockTransferListItem> search(SearchStockTransfersQuery query) {
        BranchRef authorized = access.requireView(
                query.keycloakUserId(), query.branchCode()
        );
        PageResponse<ReadStockTransferPort.StockTransferSource> page = readPort.search(
                new ReadStockTransferPort.SearchCriteria(
                        authorized.id(),
                        query.productSku(),
                        query.status(),
                        query.pageIndex(),
                        query.size()
                )
        );
        Set<Long> branchIds = new HashSet<>();
        page.items().forEach(source -> {
            branchIds.add(source.fromBranchId());
            branchIds.add(source.toBranchId());
        });
        Map<Long, BranchRef> branches = access.requireBranchesByIds(branchIds);
        return page.map(source -> InventoryAssemblers.transferListItem(
                source,
                branches.get(source.fromBranchId()),
                branches.get(source.toBranchId())
        ));
    }

    private ReadStockTransferPort.StockTransferSource requireTransfer(String code) {
        return readPort.findTransferByCode(code)
                .orElseThrow(() -> DomainException.notFound(
                        "Stock transfer not found: " + code
                ));
    }

    private static void requireParticipatingBranch(
            ReadStockTransferPort.StockTransferSource source,
            BranchRef authorized
    ) {
        if (source.fromBranchId() != authorized.id()
                && source.toBranchId() != authorized.id()) {
            throw DomainException.notFound(
                    "Stock transfer not found in branch: " + source.code()
            );
        }
    }
}
