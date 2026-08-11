package com.gym.promotion.application.port.in;

import com.gym.promotion.application.command.ChangeCouponStatusCommand;
import com.gym.promotion.application.command.CreateCouponCommand;
import com.gym.promotion.application.command.UpdateCouponCommand;
import com.gym.promotion.application.view.CouponDetail;

public interface ManageCouponUseCase {
    CouponDetail create(CreateCouponCommand command);

    CouponDetail update(UpdateCouponCommand command);

    CouponDetail changeStatus(ChangeCouponStatusCommand command);
}
