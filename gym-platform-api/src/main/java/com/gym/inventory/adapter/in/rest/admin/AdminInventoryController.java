package com.gym.inventory.adapter.in.rest.admin;

import com.gym.inventory.adapter.in.rest.admin.request.CreateProductPartnerRequest;
import com.gym.inventory.adapter.in.rest.admin.request.CreateProductRequest;
import com.gym.inventory.adapter.in.rest.admin.request.CreatePurchaseOrderRequest;
import com.gym.inventory.adapter.in.rest.admin.request.ReceivePurchaseOrderRequest;
import com.gym.inventory.adapter.in.rest.admin.request.CreateStockAdjustmentRequest;
import com.gym.inventory.adapter.in.rest.admin.request.CreateStockTransferRequest;
import com.gym.inventory.adapter.in.rest.admin.response.InventoryStockResponse;
import com.gym.inventory.adapter.in.rest.admin.response.ProductPartnerResponse;
import com.gym.inventory.adapter.in.rest.admin.response.ProductResponse;
import com.gym.inventory.adapter.in.rest.admin.response.PurchaseOrderListResponse;
import com.gym.inventory.adapter.in.rest.admin.response.PurchaseOrderResponse;
import com.gym.inventory.adapter.in.rest.admin.response.StockMovementResponse;
import com.gym.inventory.adapter.in.rest.admin.response.ProductBatchResponse;
import com.gym.inventory.adapter.in.rest.admin.response.StockAdjustmentResponse;
import com.gym.inventory.adapter.in.rest.admin.response.StockTransferListResponse;
import com.gym.inventory.adapter.in.rest.admin.response.StockTransferResponse;
import com.gym.inventory.application.command.CreateProductCommand;
import com.gym.inventory.application.command.CreateProductPartnerCommand;
import com.gym.inventory.application.command.CreatePurchaseOrderCommand;
import com.gym.inventory.application.command.PurchaseOrderActionCommand;
import com.gym.inventory.application.command.ReceivePurchaseOrderCommand;
import com.gym.inventory.application.command.CreateStockAdjustmentCommand;
import com.gym.inventory.application.command.CreateStockTransferCommand;
import com.gym.inventory.application.command.StockTransferActionCommand;
import com.gym.inventory.application.port.in.ManageProductPartnerUseCase;
import com.gym.inventory.application.port.in.ManageProductUseCase;
import com.gym.inventory.application.port.in.ManagePurchaseOrderUseCase;
import com.gym.inventory.application.port.in.QueryInventoryStockUseCase;
import com.gym.inventory.application.port.in.QueryProductPartnerUseCase;
import com.gym.inventory.application.port.in.QueryProductUseCase;
import com.gym.inventory.application.port.in.QueryPurchaseOrderUseCase;
import com.gym.inventory.application.port.in.QueryStockMovementUseCase;
import com.gym.inventory.application.port.in.ManageStockAdjustmentUseCase;
import com.gym.inventory.application.port.in.ManageStockTransferUseCase;
import com.gym.inventory.application.port.in.QueryProductBatchUseCase;
import com.gym.inventory.application.port.in.QueryStockAdjustmentUseCase;
import com.gym.inventory.application.port.in.QueryStockTransferUseCase;
import com.gym.inventory.application.query.GetInventoryResourceQuery;
import com.gym.inventory.application.query.SearchInventoryStockQuery;
import com.gym.inventory.application.query.SearchProductPartnersQuery;
import com.gym.inventory.application.query.SearchProductsQuery;
import com.gym.inventory.application.query.SearchPurchaseOrdersQuery;
import com.gym.inventory.application.query.SearchStockMovementsQuery;
import com.gym.inventory.application.query.SearchProductBatchesQuery;
import com.gym.inventory.application.query.SearchStockAdjustmentsQuery;
import com.gym.inventory.application.query.SearchStockTransfersQuery;
import com.gym.inventory.application.view.PurchaseOrderDetail;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/inventory")
class AdminInventoryController {
    private final ManageProductPartnerUseCase managePartners;
    private final QueryProductPartnerUseCase queryPartners;
    private final ManageProductUseCase manageProducts;
    private final QueryProductUseCase queryProducts;
    private final ManagePurchaseOrderUseCase managePurchaseOrders;
    private final QueryPurchaseOrderUseCase queryPurchaseOrders;
    private final QueryInventoryStockUseCase queryStock;
    private final QueryStockMovementUseCase queryMovements;
    private final QueryProductBatchUseCase queryBatches;
    private final ManageStockTransferUseCase manageTransfers;
    private final QueryStockTransferUseCase queryTransfers;
    private final ManageStockAdjustmentUseCase manageAdjustments;
    private final QueryStockAdjustmentUseCase queryAdjustments;

    AdminInventoryController(
            ManageProductPartnerUseCase managePartners,
            QueryProductPartnerUseCase queryPartners,
            ManageProductUseCase manageProducts,
            QueryProductUseCase queryProducts,
            ManagePurchaseOrderUseCase managePurchaseOrders,
            QueryPurchaseOrderUseCase queryPurchaseOrders,
            QueryInventoryStockUseCase queryStock,
            QueryStockMovementUseCase queryMovements,
            QueryProductBatchUseCase queryBatches,
            ManageStockTransferUseCase manageTransfers,
            QueryStockTransferUseCase queryTransfers,
            ManageStockAdjustmentUseCase manageAdjustments,
            QueryStockAdjustmentUseCase queryAdjustments
    ) {
        this.managePartners = managePartners;
        this.queryPartners = queryPartners;
        this.manageProducts = manageProducts;
        this.queryProducts = queryProducts;
        this.managePurchaseOrders = managePurchaseOrders;
        this.queryPurchaseOrders = queryPurchaseOrders;
        this.queryStock = queryStock;
        this.queryMovements = queryMovements;
        this.queryBatches = queryBatches;
        this.manageTransfers = manageTransfers;
        this.queryTransfers = queryTransfers;
        this.manageAdjustments = manageAdjustments;
        this.queryAdjustments = queryAdjustments;
    }

    @PostMapping("/partners")
    ApiResponse<ProductPartnerResponse> createPartner(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateProductPartnerRequest request
    ) {
        return ApiResponse.success(
                "PRODUCT_PARTNER_CREATED",
                "Product partner created",
                ProductPartnerResponse.fromDomain(managePartners.create(
                        CreateProductPartnerCommand.from(
                                request.branchCode(),
                                request.name(),
                                request.type(),
                                request.contact(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/partners/{partnerCode}")
    ApiResponse<ProductPartnerResponse> getPartner(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String partnerCode,
            @RequestParam String branchCode
    ) {
        return ApiResponse.success(
                "PRODUCT_PARTNER_FETCHED",
                "Product partner fetched",
                ProductPartnerResponse.fromDomain(queryPartners.get(
                        GetInventoryResourceQuery.from(
                                partnerCode,
                                branchCode,
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/partners")
    ApiResponse<PageResponse<ProductPartnerResponse>> searchPartners(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "PRODUCT_PARTNERS_SEARCHED",
                "Product partners fetched",
                queryPartners.search(SearchProductPartnersQuery.from(
                        branchCode,
                        keyword,
                        type,
                        active,
                        jwt.getSubject(),
                        page,
                        size
                )).map(ProductPartnerResponse::fromDomain)
        );
    }

    @PostMapping("/products")
    ApiResponse<ProductResponse> createProduct(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateProductRequest request
    ) {
        return ApiResponse.success(
                "PRODUCT_CREATED",
                "Product created",
                ProductResponse.fromDomain(manageProducts.create(CreateProductCommand.from(
                        request.branchCode(),
                        request.name(),
                        request.category(),
                        request.productType(),
                        request.partnerCode(),
                        request.price(),
                        request.currency(),
                        request.trackBatch(),
                        jwt.getSubject()
                )))
        );
    }

    @GetMapping("/products/{productSku}")
    ApiResponse<ProductResponse> getProduct(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String productSku,
            @RequestParam String branchCode
    ) {
        return ApiResponse.success(
                "PRODUCT_FETCHED",
                "Product fetched",
                ProductResponse.fromDomain(queryProducts.get(
                        GetInventoryResourceQuery.from(
                                productSku,
                                branchCode,
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/products")
    ApiResponse<PageResponse<ProductResponse>> searchProducts(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean trackBatch,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "PRODUCTS_SEARCHED",
                "Products fetched",
                queryProducts.search(SearchProductsQuery.from(
                        branchCode,
                        keyword,
                        productType,
                        active,
                        trackBatch,
                        jwt.getSubject(),
                        page,
                        size
                )).map(ProductResponse::fromDomain)
        );
    }

    @PostMapping("/purchase-orders")
    ApiResponse<PurchaseOrderResponse> createPurchaseOrder(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreatePurchaseOrderRequest request
    ) {
        return purchaseOrderResponse(
                "PURCHASE_ORDER_CREATED",
                "Purchase order created",
                managePurchaseOrders.create(CreatePurchaseOrderCommand.from(
                        request.branchCode(),
                        request.partnerCode(),
                        request.toInputs(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/purchase-orders/{purchaseOrderCode}")
    ApiResponse<PurchaseOrderResponse> getPurchaseOrder(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String purchaseOrderCode,
            @RequestParam String branchCode
    ) {
        return purchaseOrderResponse(
                "PURCHASE_ORDER_FETCHED",
                "Purchase order fetched",
                queryPurchaseOrders.get(GetInventoryResourceQuery.from(
                        purchaseOrderCode,
                        branchCode,
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/purchase-orders")
    ApiResponse<PageResponse<PurchaseOrderListResponse>> searchPurchaseOrders(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String partnerCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "PURCHASE_ORDERS_SEARCHED",
                "Purchase orders fetched",
                queryPurchaseOrders.search(SearchPurchaseOrdersQuery.from(
                        branchCode,
                        keyword,
                        status,
                        partnerCode,
                        jwt.getSubject(),
                        page,
                        size
                )).map(PurchaseOrderListResponse::fromDomain)
        );
    }

    @PostMapping("/purchase-orders/{purchaseOrderCode}/order")
    ApiResponse<PurchaseOrderResponse> orderPurchaseOrder(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String purchaseOrderCode
    ) {
        return purchaseOrderResponse(
                "PURCHASE_ORDER_ORDERED",
                "Purchase order submitted to partner",
                managePurchaseOrders.order(PurchaseOrderActionCommand.from(
                        purchaseOrderCode,
                        jwt.getSubject()
                ))
        );
    }

    @PostMapping("/purchase-orders/{purchaseOrderCode}/receive")
    ApiResponse<PurchaseOrderResponse> receivePurchaseOrder(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String purchaseOrderCode,
            @RequestBody(required = false) ReceivePurchaseOrderRequest request
    ) {
        return purchaseOrderResponse(
                "PURCHASE_ORDER_RECEIVED",
                "Purchase order received into branch stock",
                managePurchaseOrders.receive(ReceivePurchaseOrderCommand.from(
                        purchaseOrderCode,
                        request == null ? java.util.List.of() : request.toInputs(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/stock")
    ApiResponse<PageResponse<InventoryStockResponse>> searchStock(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String productType,
            @RequestParam(required = false) Boolean lowStock,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "INVENTORY_STOCK_SEARCHED",
                "Inventory stock fetched",
                queryStock.search(SearchInventoryStockQuery.from(
                        branchCode,
                        keyword,
                        productType,
                        lowStock,
                        jwt.getSubject(),
                        page,
                        size
                )).map(InventoryStockResponse::fromDomain)
        );
    }

    @GetMapping("/stock-movements")
    ApiResponse<PageResponse<StockMovementResponse>> searchMovements(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String productSku,
            @RequestParam(required = false) String movementType,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "STOCK_MOVEMENTS_SEARCHED",
                "Stock movements fetched",
                queryMovements.search(SearchStockMovementsQuery.from(
                        branchCode,
                        productSku,
                        movementType,
                        jwt.getSubject(),
                        page,
                        size
                )).map(StockMovementResponse::fromDomain)
        );
    }

    @GetMapping("/batches")
    ApiResponse<PageResponse<ProductBatchResponse>> searchBatches(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String productSku,
            @RequestParam(required = false) Boolean expired,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "PRODUCT_BATCHES_SEARCHED",
                "Product batches fetched",
                queryBatches.search(SearchProductBatchesQuery.from(
                        branchCode,
                        productSku,
                        expired,
                        jwt.getSubject(),
                        page,
                        size
                )).map(ProductBatchResponse::fromDomain)
        );
    }

    @PostMapping("/stock-transfers")
    ApiResponse<StockTransferResponse> createStockTransfer(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateStockTransferRequest request
    ) {
        return stockTransferResponse(
                "STOCK_TRANSFER_CREATED",
                "Stock transfer created",
                manageTransfers.create(CreateStockTransferCommand.from(
                        request.productSku(),
                        request.fromBranchCode(),
                        request.toBranchCode(),
                        request.quantity(),
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/stock-transfers/{transferCode}")
    ApiResponse<StockTransferResponse> getStockTransfer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String transferCode,
            @RequestParam String branchCode
    ) {
        return stockTransferResponse(
                "STOCK_TRANSFER_FETCHED",
                "Stock transfer fetched",
                queryTransfers.get(GetInventoryResourceQuery.from(
                        transferCode,
                        branchCode,
                        jwt.getSubject()
                ))
        );
    }

    @GetMapping("/stock-transfers")
    ApiResponse<PageResponse<StockTransferListResponse>> searchStockTransfers(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String productSku,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "STOCK_TRANSFERS_SEARCHED",
                "Stock transfers fetched",
                queryTransfers.search(SearchStockTransfersQuery.from(
                        branchCode,
                        productSku,
                        status,
                        jwt.getSubject(),
                        page,
                        size
                )).map(StockTransferListResponse::fromDomain)
        );
    }

    @PostMapping("/stock-transfers/{transferCode}/dispatch")
    ApiResponse<StockTransferResponse> dispatchStockTransfer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String transferCode
    ) {
        return stockTransferResponse(
                "STOCK_TRANSFER_DISPATCHED",
                "Stock transfer dispatched",
                manageTransfers.dispatch(StockTransferActionCommand.from(
                        transferCode, jwt.getSubject()
                ))
        );
    }

    @PostMapping("/stock-transfers/{transferCode}/complete")
    ApiResponse<StockTransferResponse> completeStockTransfer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String transferCode
    ) {
        return stockTransferResponse(
                "STOCK_TRANSFER_COMPLETED",
                "Stock transfer received by destination branch",
                manageTransfers.complete(StockTransferActionCommand.from(
                        transferCode, jwt.getSubject()
                ))
        );
    }

    @PostMapping("/stock-transfers/{transferCode}/cancel")
    ApiResponse<StockTransferResponse> cancelStockTransfer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String transferCode
    ) {
        return stockTransferResponse(
                "STOCK_TRANSFER_CANCELLED",
                "Stock transfer cancelled",
                manageTransfers.cancel(StockTransferActionCommand.from(
                        transferCode, jwt.getSubject()
                ))
        );
    }

    @PostMapping("/stock-adjustments")
    ApiResponse<StockAdjustmentResponse> createStockAdjustment(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateStockAdjustmentRequest request
    ) {
        return ApiResponse.success(
                "STOCK_ADJUSTMENT_CREATED",
                "Stock adjustment created",
                StockAdjustmentResponse.fromDomain(manageAdjustments.create(
                        CreateStockAdjustmentCommand.from(
                                request.branchCode(),
                                request.productSku(),
                                request.batchNo(),
                                request.expiryDate(),
                                request.quantityDelta(),
                                request.reason(),
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/stock-adjustments/{adjustmentCode}")
    ApiResponse<StockAdjustmentResponse> getStockAdjustment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String adjustmentCode,
            @RequestParam String branchCode
    ) {
        return ApiResponse.success(
                "STOCK_ADJUSTMENT_FETCHED",
                "Stock adjustment fetched",
                StockAdjustmentResponse.fromDomain(queryAdjustments.get(
                        GetInventoryResourceQuery.from(
                                adjustmentCode,
                                branchCode,
                                jwt.getSubject()
                        )
                ))
        );
    }

    @GetMapping("/stock-adjustments")
    ApiResponse<PageResponse<StockAdjustmentResponse>> searchStockAdjustments(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String productSku,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        return ApiResponse.success(
                "STOCK_ADJUSTMENTS_SEARCHED",
                "Stock adjustments fetched",
                queryAdjustments.search(SearchStockAdjustmentsQuery.from(
                        branchCode,
                        productSku,
                        jwt.getSubject(),
                        page,
                        size
                )).map(StockAdjustmentResponse::fromDomain)
        );
    }

    private static ApiResponse<StockTransferResponse> stockTransferResponse(
            String code,
            String message,
            com.gym.inventory.application.view.StockTransferDetail detail
    ) {
        return ApiResponse.success(
                code, message, StockTransferResponse.fromDomain(detail)
        );
    }

    private static ApiResponse<PurchaseOrderResponse> purchaseOrderResponse(
            String code,
            String message,
            PurchaseOrderDetail detail
    ) {
        return ApiResponse.success(code, message, PurchaseOrderResponse.fromDomain(detail));
    }
}
