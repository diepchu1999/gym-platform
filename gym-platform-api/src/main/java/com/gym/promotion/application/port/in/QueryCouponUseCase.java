package com.gym.promotion.application.port.in;

import com.gym.promotion.application.query.SearchCouponsQuery;
import com.gym.promotion.application.view.CouponDetail;
import com.gym.shared.api.PageResponse;

public interface QueryCouponUseCase {
    CouponDetail get(String code, String authorizationBranchCode, String keycloakUserId);

    PageResponse<CouponDetail> search(SearchCouponsQuery query);
}
