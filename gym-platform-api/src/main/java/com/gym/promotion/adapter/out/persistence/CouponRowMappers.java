package com.gym.promotion.adapter.out.persistence;

import com.gym.promotion.application.port.out.ReadCouponPort;
import com.gym.promotion.domain.CouponDiscountType;
import com.gym.promotion.domain.CouponScope;
import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.persistence.Rows;

import java.sql.ResultSet;
import java.sql.SQLException;

final class CouponRowMappers {
    private CouponRowMappers() {
    }

    static ReadCouponPort.CouponSource coupon(ResultSet rs, int rowNum) throws SQLException {
        return new ReadCouponPort.CouponSource(
                Rows.longValue(rs, "id"),
                Rows.string(rs, "code"),
                Rows.string(rs, "name"),
                CouponDiscountType.valueOf(Rows.string(rs, "discount_type")),
                rs.getBigDecimal("discount_value"),
                CouponScope.valueOf(Rows.string(rs, "applies_to")),
                rs.getBoolean("is_student_discount"),
                Rows.dateTime(rs, "valid_from"),
                Rows.dateTime(rs, "valid_to"),
                integerOrNull(rs, "usage_limit"),
                rs.getInt("used_count"),
                rs.getInt("per_member_limit"),
                CouponStatus.valueOf(Rows.string(rs, "status")),
                Rows.dateTime(rs, "created_at"),
                Rows.dateTime(rs, "updated_at")
        );
    }

    static ReadCouponPort.ReservationSource reservation(ResultSet rs, int rowNum)
            throws SQLException {
        return new ReadCouponPort.ReservationSource(
                Rows.longValue(rs, "id"),
                Rows.longValue(rs, "coupon_id"),
                Rows.longValue(rs, "member_id"),
                Rows.longValue(rs, "order_id"),
                Rows.string(rs, "status"),
                Rows.dateTime(rs, "expires_at")
        );
    }

    private static Integer integerOrNull(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
}
