package com.gym.promotion.application.service;

import com.gym.promotion.api.CouponDirectory;
import com.gym.promotion.api.CouponRef;
import com.gym.promotion.application.port.out.ReadCouponPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
class CouponDirectoryService implements CouponDirectory {
    private final ReadCouponPort readPort;

    CouponDirectoryService(ReadCouponPort readPort) {
        this.readPort = readPort;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CouponRef> findById(long couponId) {
        return readPort.findById(couponId)
                .map(coupon -> new CouponRef(coupon.id(), coupon.code()));
    }
}
