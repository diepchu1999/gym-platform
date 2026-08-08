package com.gym.inventory.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.inventory.application.port.out.ReadInventoryConstraintContextPort;
import com.gym.inventory.application.port.out.ReadInventoryConstraintContextPort.ProductContext;
import com.gym.inventory.application.port.out.ReadInventoryConstraintContextPort.TransferContext;
import com.gym.shared.error.DataIntegrityViolationMessageResolver;
import com.gym.shared.persistence.SqlErrors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
class InventoryIntegrityViolationMessageResolver
        implements DataIntegrityViolationMessageResolver {
    private static final String BATCH_STOCK_CONSTRAINT = "ck_batch_stock_consistency";
    private static final String TRANSFER_BATCH_TOTAL_CONSTRAINT =
            "ck_stock_transfer_batch_total";
    private static final String UNTRACKED_TRANSFER_BATCH_CONSTRAINT =
            "ck_untracked_transfer_has_no_batches";
    private static final String PRODUCT_REQUIRES_TRACKING_CONSTRAINT =
            "ck_product_batch_requires_tracking";

    private static final Pattern BATCH_STOCK_MESSAGE = Pattern.compile(
            "Batch aggregate (\\d+) differs from inventory stock (\\d+) "
                    + "for product (\\d+), branch (\\d+)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern TRANSFER_BATCH_TOTAL_MESSAGE = Pattern.compile(
            "Transfer batch total (\\d+) differs from transfer quantity (\\d+) "
                    + "for transfer (\\d+)",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern UNTRACKED_TRANSFER_BATCH_MESSAGE = Pattern.compile(
            "Non-batch product transfer (\\d+) cannot have batch details",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern PRODUCT_REQUIRES_TRACKING_MESSAGE = Pattern.compile(
            "Product (\\d+) does not track batches",
            Pattern.CASE_INSENSITIVE
    );

    private final ReadInventoryConstraintContextPort contexts;
    private final BranchDirectory branches;

    InventoryIntegrityViolationMessageResolver(
            ReadInventoryConstraintContextPort contexts,
            BranchDirectory branches
    ) {
        this.contexts = contexts;
        this.branches = branches;
    }

    /**
     * Runs after the failed write transaction has rolled back, so these lookups use a new
     * read-only transaction and can safely resolve internal IDs to business codes.
     */
    @Override
    @Transactional(readOnly = true)
    public Optional<String> resolve(Throwable exception) {
        if (SqlErrors.mentionsConstraint(exception, BATCH_STOCK_CONSTRAINT)) {
            return resolveBatchStock(exception);
        }
        if (SqlErrors.mentionsConstraint(exception, TRANSFER_BATCH_TOTAL_CONSTRAINT)) {
            return resolveTransferBatchTotal(exception);
        }
        if (SqlErrors.mentionsConstraint(exception, UNTRACKED_TRANSFER_BATCH_CONSTRAINT)) {
            return resolveUntrackedTransferBatch(exception);
        }
        if (SqlErrors.mentionsConstraint(exception, PRODUCT_REQUIRES_TRACKING_CONSTRAINT)) {
            return resolveProductRequiresTracking(exception);
        }
        return Optional.empty();
    }

    private Optional<String> resolveBatchStock(Throwable exception) {
        return match(exception, "Batch aggregate", BATCH_STOCK_MESSAGE)
                .map(match -> {
                    long productId = Long.parseLong(match.group(3));
                    long branchId = Long.parseLong(match.group(4));
                    String sku = contexts.findProductContext(productId)
                            .map(ProductContext::sku)
                            .orElse("unknown product");
                    String branchCode = branches.findRefById(branchId)
                            .map(BranchRef::code)
                            .orElse("unknown branch");
                    return "Batch stock " + match.group(1)
                            + " does not match aggregate stock " + match.group(2)
                            + " for product " + sku + " at branch " + branchCode
                            + ". Run inventory reconciliation before retrying.";
                })
                .or(() -> Optional.of(
                        "Batch stock does not match aggregate inventory stock. "
                                + "Run inventory reconciliation before retrying."
                ));
    }

    private Optional<String> resolveTransferBatchTotal(Throwable exception) {
        return match(exception, "Transfer batch total", TRANSFER_BATCH_TOTAL_MESSAGE)
                .map(match -> transferMessage(
                        Long.parseLong(match.group(3)),
                        "Transferred batch quantity " + match.group(1)
                                + " does not match transfer quantity " + match.group(2)
                ))
                .or(() -> Optional.of(
                        "Transferred batch quantity does not match the stock transfer quantity. "
                                + "Review the batch allocation before retrying."
                ));
    }

    private Optional<String> resolveUntrackedTransferBatch(Throwable exception) {
        return match(exception, "Non-batch product transfer", UNTRACKED_TRANSFER_BATCH_MESSAGE)
                .map(match -> transferMessage(
                        Long.parseLong(match.group(1)),
                        "A non-batch product transfer cannot contain batch details"
                ))
                .or(() -> Optional.of(
                        "A non-batch product transfer cannot contain batch details."
                ));
    }

    private Optional<String> resolveProductRequiresTracking(Throwable exception) {
        return match(exception, "does not track batches", PRODUCT_REQUIRES_TRACKING_MESSAGE)
                .map(match -> contexts.findProductContext(Long.parseLong(match.group(1)))
                        .map(ProductContext::sku)
                        .map(sku -> "Product " + sku
                                + " does not track batches and cannot receive batch details.")
                        .orElse("This product does not track batches and cannot receive batch details."))
                .or(() -> Optional.of(
                        "This product does not track batches and cannot receive batch details."
                ));
    }

    private String transferMessage(long transferId, String problem) {
        return contexts.findTransferContext(transferId)
                .map(transfer -> problem + " for transfer " + transfer.code()
                        + " (product " + transfer.productSku()
                        + ", " + branchCode(transfer.fromBranchId())
                        + " -> " + branchCode(transfer.toBranchId()) + ").")
                .orElse(problem + ". Review the transfer before retrying.");
    }

    private String branchCode(long branchId) {
        return branches.findRefById(branchId)
                .map(BranchRef::code)
                .orElse("unknown branch");
    }

    private static Optional<Matcher> match(
            Throwable exception,
            String messageFragment,
            Pattern pattern
    ) {
        return SqlErrors.findSqlMessageContaining(exception, messageFragment)
                .map(pattern::matcher)
                .filter(Matcher::find);
    }
}
