package com.gym.promotion.adapter.in.rest.admin;

import com.gym.promotion.adapter.in.rest.admin.request.ChangeCouponStatusRequest;
import com.gym.promotion.adapter.in.rest.admin.request.CreateCouponRequest;
import com.gym.promotion.adapter.in.rest.admin.request.UpdateCouponRequest;
import com.gym.promotion.adapter.in.rest.admin.response.CouponResponse;
import com.gym.promotion.application.command.ChangeCouponStatusCommand;
import com.gym.promotion.application.command.CreateCouponCommand;
import com.gym.promotion.application.command.UpdateCouponCommand;
import com.gym.promotion.application.port.in.ManageCouponUseCase;
import com.gym.promotion.application.port.in.QueryCouponUseCase;
import com.gym.promotion.application.query.SearchCouponsQuery;
import com.gym.shared.api.ApiResponse;
import com.gym.shared.api.PageResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/coupons")
class AdminCouponController {
    private final ManageCouponUseCase manageCoupons;
    private final QueryCouponUseCase queryCoupons;

    AdminCouponController(ManageCouponUseCase manageCoupons, QueryCouponUseCase queryCoupons) {
        this.manageCoupons = manageCoupons;
        this.queryCoupons = queryCoupons;
    }

    @PostMapping
    ApiResponse<CouponResponse> create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody CreateCouponRequest request
    ) {
        return ApiResponse.success(
                "COUPON_CREATED", "Coupon created",
                CouponResponse.from(manageCoupons.create(CreateCouponCommand.from(
                        request.code(), request.name(), request.discountType(),
                        request.discountValue(), request.appliesTo(), request.studentDiscount(),
                        request.validFrom(), request.validTo(), request.usageLimit(),
                        request.perMemberLimit(), request.authorizationBranchCode(),
                        jwt.getSubject()
                )))
        );
    }

    @PatchMapping("/{code}")
    ApiResponse<CouponResponse> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String code,
            @RequestBody UpdateCouponRequest request
    ) {
        return ApiResponse.success(
                "COUPON_UPDATED", "Coupon updated",
                CouponResponse.from(manageCoupons.update(UpdateCouponCommand.from(
                        code, request.name(), request.discountType(), request.discountValue(),
                        request.appliesTo(), request.studentDiscount(), request.validFrom(),
                        request.validTo(), request.usageLimit(), request.perMemberLimit(),
                        request.authorizationBranchCode(), jwt.getSubject()
                )))
        );
    }

    @PatchMapping("/{code}/status")
    ApiResponse<CouponResponse> changeStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String code,
            @RequestBody ChangeCouponStatusRequest request
    ) {
        return ApiResponse.success(
                "COUPON_STATUS_CHANGED", "Coupon status changed",
                CouponResponse.from(manageCoupons.changeStatus(ChangeCouponStatusCommand.from(
                        code, request.status(), request.authorizationBranchCode(), jwt.getSubject()
                )))
        );
    }

    @GetMapping("/{code}")
    ApiResponse<CouponResponse> get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String code,
            @RequestParam String authorizationBranchCode
    ) {
        return ApiResponse.success(
                "COUPON_FETCHED", "Coupon fetched",
                CouponResponse.from(queryCoupons.get(
                        code, authorizationBranchCode, jwt.getSubject()
                ))
        );
    }

    @GetMapping
    ApiResponse<PageResponse<CouponResponse>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam String authorizationBranchCode,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String appliesTo,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
    ) {
        PageResponse<CouponResponse> result = queryCoupons.search(SearchCouponsQuery.from(
                authorizationBranchCode, status, appliesTo, keyword,
                page, size, jwt.getSubject()
        )).map(CouponResponse::from);
        return ApiResponse.success("COUPONS_SEARCHED", "Coupons fetched", result);
    }
}
