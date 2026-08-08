package com.gym.inventory.application.service;

import com.gym.inventory.api.InventorySaleDirectory;
import com.gym.inventory.api.InventorySaleProvisioning;
import com.gym.inventory.api.InventorySaleQuote;
import com.gym.inventory.api.InventorySaleRef;
import com.gym.inventory.api.InventorySaleType;
import com.gym.inventory.application.port.out.ReadInventoryStockPort;
import com.gym.inventory.application.port.out.ReadProductBatchPort;
import com.gym.inventory.application.port.out.ReadProductPort;
import com.gym.inventory.application.port.out.WriteInventoryStockPort;
import com.gym.inventory.application.port.out.WriteProductBatchPort;
import com.gym.inventory.domain.FefoBatchAllocator;
import com.gym.inventory.domain.InventoryBusinessTime;
import com.gym.inventory.domain.InventorySalePricingPolicy;
import com.gym.inventory.domain.PantrySaleWindow;
import com.gym.inventory.domain.ProductType;
import com.gym.messaging.api.OutboxRecorder;
import com.gym.shared.error.DomainException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
class InventorySaleService implements InventorySaleDirectory, InventorySaleProvisioning {
    private final ReadProductPort products;
    private final ReadInventoryStockPort stock;
    private final ReadProductBatchPort batches;
    private final WriteProductBatchPort batchWriter;
    private final WriteInventoryStockPort stockWriter;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;

    InventorySaleService(
            ReadProductPort products,
            ReadInventoryStockPort stock,
            ReadProductBatchPort batches,
            WriteProductBatchPort batchWriter,
            WriteInventoryStockPort stockWriter,
            OutboxRecorder outboxRecorder,
            Clock clock
    ) {
        this.products = products;
        this.stock = stock;
        this.batches = batches;
        this.batchWriter = batchWriter;
        this.stockWriter = stockWriter;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public InventorySaleQuote quote(
            long branchId,
            InventorySaleType saleType,
            List<RequestedItem> requestedItems
    ) {
        requirePantryWindowAtOrderCreation(saleType);
        Map<String, RequestedItem> requestedBySku = requestedBySku(requestedItems);
        Map<String, ReadProductPort.ProductSource> productsBySku = products
                .findBySkus(requestedBySku.keySet()).stream()
                .collect(Collectors.toMap(
                        ReadProductPort.ProductSource::sku,
                        Function.identity()
                ));
        requireAllSkusExist(requestedBySku.keySet(), productsBySku.keySet());

        LocalDate transactionDate = InventoryBusinessTime.today(clock);
        List<InventorySaleQuote.Item> quotedItems = requestedBySku.values().stream()
                .sorted(java.util.Comparator.comparing(RequestedItem::productSku))
                .map(item -> quoteItem(
                        branchId,
                        saleType,
                        item,
                        productsBySku.get(item.productSku()),
                        transactionDate
                ))
                .toList();
        String currency = requireSingleCurrency(
                quotedItems.stream()
                        .map(item -> productsBySku.get(item.productSku()).currency())
                        .toList()
        );
        BigDecimal total = InventorySalePricingPolicy.totalAmount(
                quotedItems.stream().map(InventorySaleQuote.Item::lineAmount).toList()
        );
        return new InventorySaleQuote(currency, total, quotedItems);
    }

    @Override
    @Transactional(readOnly = true)
    public void validateSnapshot(
            long branchId,
            InventorySaleType saleType,
            String currency,
            List<SnapshotItem> items
    ) {
        if (branchId <= 0 || items == null || items.isEmpty()) {
            throw DomainException.validation("Sale payment requires at least one item");
        }
        requireCurrency(currency);
        requireUniqueProductIds(items.stream().map(SnapshotItem::productId).toList());
        Map<Long, ReadProductPort.ProductSource> productsById = products
                .findByIds(items.stream().map(SnapshotItem::productId).toList()).stream()
                .collect(Collectors.toMap(
                        ReadProductPort.ProductSource::id,
                        Function.identity()
                ));
        requireAllProductIdsExist(
                items.stream().map(SnapshotItem::productId).toList(),
                productsById.keySet()
        );
        for (SnapshotItem item : items) {
            ReadProductPort.ProductSource product = productsById.get(item.productId());
            requireSaleProduct(product, saleType);
            if (!currency.equals(product.currency())) {
                throw DomainException.conflict(
                        "Product " + product.sku() + " currency " + product.currency()
                                + " does not match order currency " + currency
                );
            }
            BigDecimal expectedLine = InventorySalePricingPolicy.lineAmount(
                    item.unitPrice(), item.quantity()
            );
            if (expectedLine.compareTo(item.lineAmount()) != 0) {
                throw DomainException.conflict(
                        "Order line amount does not match quantity and unit price for product "
                                + product.sku()
                );
            }
        }
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public InventorySaleRef activate(Activation activation) {
        requireActivation(activation);
        List<Line> lines = activation.lines().stream()
                .sorted(java.util.Comparator.comparingLong(Line::productId))
                .toList();
        requireUniqueProductIds(lines.stream().map(Line::productId).toList());
        Map<Long, ReadProductPort.ProductSource> productsById = products
                .findByIds(lines.stream().map(Line::productId).toList()).stream()
                .collect(Collectors.toMap(
                        ReadProductPort.ProductSource::id,
                        Function.identity()
                ));
        requireAllProductIdsExist(
                lines.stream().map(Line::productId).toList(), productsById.keySet()
        );

        LocalDate transactionDate = InventoryBusinessTime.today(clock);
        int totalQuantity = 0;
        for (Line line : lines) {
            ReadProductPort.ProductSource product = productsById.get(line.productId());
            requireSaleProduct(product, activation.saleType());
            if (!activation.currency().equals(product.currency())) {
                throw DomainException.conflict(
                        "Product " + product.sku() + " currency " + product.currency()
                                + " does not match order currency " + activation.currency()
                );
            }
            if (product.trackBatch()) {
                deductTrackedBatches(activation, line, product, transactionDate);
            }
            stockWriter.recordSale(new WriteInventoryStockPort.SaleStockChange(
                    line.orderItemId(),
                    activation.orderCode(),
                    line.productId(),
                    activation.branchId(),
                    line.quantity(),
                    activation.soldByStaffId()
            )).orElseThrow(() -> DomainException.conflict(
                    "Insufficient stock for product " + product.sku()
                            + " at this branch"
            ));
            totalQuantity = addQuantity(totalQuantity, line.quantity());
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("orderCode", activation.orderCode());
        payload.put("saleType", activation.saleType().name());
        payload.put("branchId", activation.branchId());
        payload.put("totalQuantity", totalQuantity);
        outboxRecorder.record(
                "inventory_sale", activation.orderId(), "InventorySaleCompleted", payload
        );
        return new InventorySaleRef(activation.orderCode(), totalQuantity);
    }

    private InventorySaleQuote.Item quoteItem(
            long branchId,
            InventorySaleType saleType,
            RequestedItem item,
            ReadProductPort.ProductSource product,
            LocalDate transactionDate
    ) {
        requireSaleProduct(product, saleType);
        int available = stock.findSaleableQuantity(
                        product.id(), branchId, product.trackBatch(), transactionDate
                )
                .orElse(0);
        if (available < item.quantity()) {
            throw DomainException.conflict(
                    "Insufficient stock for product " + product.sku()
                            + ": requested " + item.quantity() + ", available " + available
            );
        }
        BigDecimal lineAmount = InventorySalePricingPolicy.lineAmount(
                product.price(), item.quantity()
        );
        return new InventorySaleQuote.Item(
                product.id(), product.sku(), product.name(), item.quantity(),
                product.price(), lineAmount
        );
    }

    private void deductTrackedBatches(
            Activation activation,
            Line line,
            ReadProductPort.ProductSource product,
            LocalDate transactionDate
    ) {
        List<FefoBatchAllocator.Allocation> allocations = FefoBatchAllocator.allocate(
                batches.lockIssuableFefo(
                        product.id(), activation.branchId(), transactionDate
                ),
                line.quantity(),
                transactionDate
        );
        for (FefoBatchAllocator.Allocation allocation : allocations) {
            batchWriter.deductSaleBatch(
                    new WriteProductBatchPort.SaleBatchDeduction(allocation)
            ).orElseThrow(() -> DomainException.conflict(
                    "Batch stock changed while selling product " + product.sku()
            ));
        }
    }

    private void requirePantryWindowAtOrderCreation(InventorySaleType saleType) {
        if (saleType == InventorySaleType.PANTRY
                && !PantrySaleWindow.isOpen(clock.instant())) {
            throw DomainException.validation(
                    "Pantry orders can only be created from 06:00 to 22:00 "
                            + "Asia/Ho_Chi_Minh"
            );
        }
    }

    private static Map<String, RequestedItem> requestedBySku(
            List<RequestedItem> requestedItems
    ) {
        if (requestedItems == null || requestedItems.isEmpty()) {
            throw DomainException.validation("Sale requires at least one item");
        }
        Map<String, RequestedItem> bySku = new LinkedHashMap<>();
        for (RequestedItem item : requestedItems) {
            if (item == null || item.productSku() == null || item.productSku().isBlank()) {
                throw DomainException.validation("productSku is required");
            }
            if (item.quantity() <= 0) {
                throw DomainException.validation("quantity must be > 0");
            }
            if (bySku.putIfAbsent(item.productSku(), item) != null) {
                throw DomainException.validation(
                        "Duplicate productSku in sale: " + item.productSku()
                );
            }
        }
        return bySku;
    }

    private static void requireSaleProduct(
            ReadProductPort.ProductSource product,
            InventorySaleType saleType
    ) {
        if (!product.active()) {
            throw DomainException.validation("Product is inactive: " + product.sku());
        }
        boolean typeMatches = saleType == InventorySaleType.PANTRY
                ? product.productType() == ProductType.PANTRY
                : product.productType() != ProductType.PANTRY;
        if (!typeMatches) {
            throw DomainException.validation(
                    "Product " + product.sku() + " is not eligible for " + saleType
            );
        }
        requireCurrency(product.currency());
    }

    private static String requireSingleCurrency(Collection<String> currencies) {
        Set<String> unique = new HashSet<>(currencies);
        if (unique.size() != 1) {
            throw DomainException.validation(
                    "All products in one sale order must use the same currency"
            );
        }
        String currency = unique.iterator().next();
        requireCurrency(currency);
        return currency;
    }

    private static void requireCurrency(String currency) {
        if (currency == null || !currency.matches("^[A-Z]{3}$")) {
            throw DomainException.validation("Product currency is invalid");
        }
    }

    private static void requireActivation(Activation activation) {
        if (activation == null
                || activation.orderId() <= 0
                || activation.orderCode() == null
                || activation.orderCode().isBlank()
                || activation.branchId() <= 0
                || activation.saleType() == null
                || activation.soldByStaffId() <= 0
                || activation.lines().isEmpty()) {
            throw DomainException.validation("Inventory sale activation is invalid");
        }
        requireCurrency(activation.currency());
        for (Line line : activation.lines()) {
            if (line.orderItemId() <= 0 || line.productId() <= 0 || line.quantity() <= 0) {
                throw DomainException.validation("Inventory sale line is invalid");
            }
        }
    }

    private static void requireUniqueProductIds(Collection<Long> productIds) {
        if (new HashSet<>(productIds).size() != productIds.size()) {
            throw DomainException.validation("A sale cannot contain duplicate products");
        }
    }

    private static void requireAllSkusExist(
            Collection<String> requested,
            Collection<String> found
    ) {
        requested.stream()
                .filter(sku -> !found.contains(sku))
                .findFirst()
                .ifPresent(sku -> {
                    throw DomainException.notFound("Product not found: " + sku);
                });
    }

    private static void requireAllProductIdsExist(
            Collection<Long> requested,
            Collection<Long> found
    ) {
        if (!found.containsAll(requested)) {
            throw DomainException.conflict("Sale references a product that no longer exists");
        }
    }

    private static int addQuantity(int current, int quantity) {
        try {
            return Math.addExact(current, quantity);
        } catch (ArithmeticException exception) {
            throw DomainException.validation(
                    "Sale total quantity exceeds the supported integer range"
            );
        }
    }
}
