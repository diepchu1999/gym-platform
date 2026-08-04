package com.gym.payment.adapter.in.rest.admin;

import com.gym.payment.adapter.in.rest.admin.request.CreatePackagePurchaseRequest;
import com.gym.payment.adapter.in.rest.admin.response.OrderDetailResponse;
import com.gym.payment.adapter.in.rest.admin.response.OrderListItemResponse;
import com.gym.payment.application.command.CreatePackagePurchaseCommand;
import com.gym.payment.application.port.in.CreatePackagePurchaseUseCase;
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
    private final GetOrderUseCase getOrder;
    private final SearchOrdersUseCase searchOrders;

    AdminCustomerOrderController(
            CreatePackagePurchaseUseCase createPackagePurchase,
            GetOrderUseCase getOrder,
            SearchOrdersUseCase searchOrders
    ) {
        this.createPackagePurchase = createPackagePurchase;
        this.getOrder = getOrder;
        this.searchOrders = searchOrders;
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
