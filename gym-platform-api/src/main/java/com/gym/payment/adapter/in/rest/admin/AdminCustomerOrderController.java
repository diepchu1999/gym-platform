package com.gym.payment.adapter.in.rest.admin;

import com.gym.payment.adapter.in.rest.admin.request.CreatePackagePurchaseRequest;
import com.gym.payment.adapter.in.rest.admin.request.CreateClassPassPurchaseRequest;
import com.gym.payment.adapter.in.rest.admin.request.CreatePtSessionPurchaseRequest;
import com.gym.payment.adapter.in.rest.admin.request.CreatePrivateRoomPurchaseRequest;
import com.gym.payment.adapter.in.rest.admin.request.CreateMassagePurchaseRequest;
import com.gym.payment.adapter.in.rest.admin.request.CreateInventorySaleRequest;
import com.gym.payment.adapter.in.rest.admin.response.OrderDetailResponse;
import com.gym.payment.adapter.in.rest.admin.response.OrderListItemResponse;
import com.gym.payment.application.command.CreatePackagePurchaseCommand;
import com.gym.payment.application.command.CreateClassPassPurchaseCommand;
import com.gym.payment.application.command.CreatePtSessionPurchaseCommand;
import com.gym.payment.application.command.CreatePrivateRoomPurchaseCommand;
import com.gym.payment.application.command.CreateMassagePurchaseCommand;
import com.gym.payment.application.command.CreateInventorySaleCommand;
import com.gym.payment.application.port.in.CreateClassPassPurchaseUseCase;
import com.gym.payment.application.port.in.CreatePackagePurchaseUseCase;
import com.gym.payment.application.port.in.CreatePtSessionPurchaseUseCase;
import com.gym.payment.application.port.in.CreatePrivateRoomPurchaseUseCase;
import com.gym.payment.application.port.in.CreateMassagePurchaseUseCase;
import com.gym.payment.application.port.in.CreateInventorySaleUseCase;
import com.gym.inventory.api.InventorySaleType;
import com.gym.payment.application.port.in.GetOrderUseCase;
import com.gym.payment.application.port.in.SearchOrdersUseCase;
import com.gym.payment.application.query.GetOrderQuery;
import com.gym.payment.application.query.SearchOrdersQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
class AdminCustomerOrderController {
    private final CreatePackagePurchaseUseCase createPackagePurchase;
    private final CreateClassPassPurchaseUseCase createClassPassPurchase;
    private final CreatePtSessionPurchaseUseCase createPtSessionPurchase;
    private final CreatePrivateRoomPurchaseUseCase createPrivateRoomPurchase;
    private final CreateMassagePurchaseUseCase createMassagePurchase;
    private final CreateInventorySaleUseCase createInventorySale;
    private final GetOrderUseCase getOrder;
    private final SearchOrdersUseCase searchOrders;

    AdminCustomerOrderController(
            CreatePackagePurchaseUseCase createPackagePurchase,
            CreateClassPassPurchaseUseCase createClassPassPurchase,
            CreatePtSessionPurchaseUseCase createPtSessionPurchase,
            CreatePrivateRoomPurchaseUseCase createPrivateRoomPurchase,
            CreateMassagePurchaseUseCase createMassagePurchase,
            CreateInventorySaleUseCase createInventorySale,
            GetOrderUseCase getOrder,
            SearchOrdersUseCase searchOrders
    ) {
        this.createPackagePurchase = createPackagePurchase;
        this.createClassPassPurchase = createClassPassPurchase;
        this.createPtSessionPurchase = createPtSessionPurchase;
        this.createPrivateRoomPurchase = createPrivateRoomPurchase;
        this.createMassagePurchase = createMassagePurchase;
        this.createInventorySale = createInventorySale;
        this.getOrder = getOrder;
        this.searchOrders = searchOrders;
    }

    @PostMapping("/pos-purchase")
    ApiResponse<OrderDetailResponse> createPosPurchase(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreateInventorySaleRequest request
    ) {
        return createInventorySale(
                jwt, idempotencyKey, request, InventorySaleType.POS_PRODUCT
        );
    }

    @PostMapping("/pantry-purchase")
    ApiResponse<OrderDetailResponse> createPantryPurchase(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreateInventorySaleRequest request
    ) {
        return createInventorySale(jwt, idempotencyKey, request, InventorySaleType.PANTRY);
    }

    private ApiResponse<OrderDetailResponse> createInventorySale(
            Jwt jwt,
            String idempotencyKey,
            CreateInventorySaleRequest request,
            InventorySaleType saleType
    ) {
        CreateInventorySaleCommand command = CreateInventorySaleCommand.from(
                request.memberCode(),
                request.branchCode(),
                saleType,
                request.items() == null ? null : request.items().stream()
                                .map(item -> item == null
                                        ? null
                                        : new CreateInventorySaleCommand.RawItem(
                                                item.productSku(), item.quantity()
                                        ))
                                .toList(),
                request.couponCode(),
                idempotencyKey,
                jwt.getSubject()
        );
        return ApiResponse.success(
                saleType == InventorySaleType.PANTRY
                        ? "PANTRY_PURCHASE_CREATED"
                        : "POS_PURCHASE_CREATED",
                "Inventory sale order created for counter payment",
                OrderDetailResponse.fromDomain(createInventorySale.handle(command))
        );
    }

    @PostMapping("/massage-purchase")
    ApiResponse<OrderDetailResponse> createMassagePurchase(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreateMassagePurchaseRequest request
    ) {
        return ApiResponse.success(
                "MASSAGE_PURCHASE_CREATED",
                "Massage payment order created",
                OrderDetailResponse.fromDomain(createMassagePurchase.handle(
                        CreateMassagePurchaseCommand.from(
                                request.bookingCode(),
                                idempotencyKey,
                                jwt.getSubject()
                        )
                ))
        );
    }

    @PostMapping("/private-room-purchase")
    ApiResponse<OrderDetailResponse> createPrivateRoomPurchase(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreatePrivateRoomPurchaseRequest request
    ) {
        return ApiResponse.success(
                "PRIVATE_ROOM_PURCHASE_CREATED",
                "Private-room payment order created",
                OrderDetailResponse.fromDomain(createPrivateRoomPurchase.handle(
                        CreatePrivateRoomPurchaseCommand.from(
                                request.bookingCode(),
                                idempotencyKey,
                                jwt.getSubject()
                        )
                ))
        );
    }

    @PostMapping("/pt-session-purchase")
    ApiResponse<OrderDetailResponse> createPtSessionPurchase(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreatePtSessionPurchaseRequest request
    ) {
        CreatePtSessionPurchaseCommand command = CreatePtSessionPurchaseCommand.from(
                request.memberCode(),
                request.branchCode(),
                request.packagePlanCode(),
                request.quantity(),
                request.couponCode(),
                idempotencyKey,
                jwt.getSubject()
        );
        return ApiResponse.success(
                "PT_SESSION_PURCHASE_CREATED",
                "PT-session purchase order created without a contract",
                OrderDetailResponse.fromDomain(createPtSessionPurchase.handle(command))
        );
    }

    @PostMapping("/class-pass-purchase")
    ApiResponse<OrderDetailResponse> createClassPassPurchase(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreateClassPassPurchaseRequest request
    ) {
        CreateClassPassPurchaseCommand command = CreateClassPassPurchaseCommand.from(
                request.memberCode(),
                request.branchCode(),
                request.packagePlanCode(),
                request.quantity(),
                request.couponCode(),
                idempotencyKey,
                jwt.getSubject()
        );
        return ApiResponse.success(
                "CLASS_PASS_PURCHASE_CREATED",
                "Class-pass purchase order created without a contract",
                OrderDetailResponse.fromDomain(createClassPassPurchase.handle(command))
        );
    }

    @PostMapping("/package-purchase")
    ApiResponse<OrderDetailResponse> createPackagePurchase(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestBody CreatePackagePurchaseRequest request
    ) {
        CreatePackagePurchaseCommand command = CreatePackagePurchaseCommand.from(
                request.memberCode(),
                request.branchCode(),
                request.packagePlanCode(),
                request.quantity(),
                request.couponCode(),
                idempotencyKey,
                jwt.getSubject()
        );
        return ApiResponse.success(
                "PACKAGE_PURCHASE_CREATED",
                "Package purchase order and contract created",
                OrderDetailResponse.fromDomain(createPackagePurchase.handle(command))
        );
    }

    @GetMapping("/{orderCode}")
    ApiResponse<OrderDetailResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String orderCode
    ) {
        return ApiResponse.success(
                "ORDER_FETCHED",
                "Order fetched",
                OrderDetailResponse.fromDomain(
                        getOrder.handle(GetOrderQuery.from(orderCode, jwt.getSubject()))
                )
        );
    }

    @GetMapping
    ApiResponse<PageResponse<OrderListItemResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String branchCode,
            @RequestParam(required = false) String memberCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<OrderListItemResponse> result = searchOrders.handle(
                        SearchOrdersQuery.from(
                                branchCode,
                                memberCode,
                                status,
                                jwt.getSubject(),
                                page,
                                size
                        )
                )
                .map(OrderListItemResponse::fromDomain);
        return ApiResponse.success("ORDERS_SEARCHED", "Orders fetched", result);
    }
}
