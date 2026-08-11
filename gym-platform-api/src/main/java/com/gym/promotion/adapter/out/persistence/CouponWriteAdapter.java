package com.gym.promotion.adapter.out.persistence;

import com.gym.promotion.application.port.out.WriteCouponPort;
import com.gym.promotion.domain.CouponStatus;
import com.gym.shared.persistence.Rows;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class CouponWriteAdapter implements WriteCouponPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    CouponWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public InsertedCoupon insert(NewCoupon coupon) {
        InsertedCoupon inserted = jdbc.queryForObject(
                sql.load(CouponSqlPaths.INSERT),
                couponParameters(coupon),
                (rs, rowNum) -> new InsertedCoupon(
                        Rows.longValue(rs, "id"),
                        Rows.string(rs, "code")
                )
        );
        if (inserted == null) {
            throw new IllegalStateException("Coupon insert returned no row");
        }
        return inserted;
    }

    @Override
    public int update(CouponUpdate coupon) {
        return jdbc.update(
                sql.load(CouponSqlPaths.UPDATE),
                couponParameters(coupon).addValue("id", coupon.id(), Types.BIGINT)
        );
    }

    @Override
    public int updateStatus(long couponId, CouponStatus expected, CouponStatus target) {
        return jdbc.update(
                sql.load(CouponSqlPaths.UPDATE_STATUS),
                new MapSqlParameterSource()
                        .addValue("id", couponId)
                        .addValue("expected", expected.name())
                        .addValue("target", target.name())
        );
    }

    @Override
    public int releaseExpiredForCoupon(long couponId, OffsetDateTime releasedAt) {
        return jdbc.update(
                sql.load(CouponSqlPaths.RELEASE_EXPIRED_FOR_COUPON),
                new MapSqlParameterSource()
                        .addValue("couponId", couponId)
                        .addValue("releasedAt", releasedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    @Override
    public int releaseNextExpiredBatch(OffsetDateTime releasedAt, int batchSize) {
        return jdbc.queryForObject(
                sql.load(CouponSqlPaths.RELEASE_EXPIRED_BATCH),
                new MapSqlParameterSource()
                        .addValue("releasedAt", releasedAt, Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("batchSize", batchSize),
                Integer.class
        );
    }

    @Override
    public Optional<InsertedReservation> reserve(Reservation reservation) {
        List<InsertedReservation> rows = jdbc.query(
                sql.load(CouponSqlPaths.RESERVE),
                new MapSqlParameterSource()
                        .addValue("couponId", reservation.couponId())
                        .addValue("memberId", reservation.memberId())
                        .addValue("orderId", reservation.orderId())
                        .addValue("subtotalAmount", reservation.subtotalAmount())
                        .addValue("discountAmount", reservation.discountAmount())
                        .addValue("totalAmount", reservation.totalAmount())
                        .addValue("currency", reservation.currency())
                        .addValue("orderType", reservation.orderType().name())
                        .addValue(
                                "studentEligibilityVerified",
                                reservation.studentEligibilityVerified()
                        )
                        .addValue("reservedAt", reservation.reservedAt(), Types.TIMESTAMP_WITH_TIMEZONE)
                        .addValue("expiresAt", reservation.expiresAt(), Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new InsertedReservation(Rows.longValue(rs, "id"))
        );
        return rows.stream().findFirst();
    }

    @Override
    public ConsumptionResult consume(long orderId, long couponId, OffsetDateTime consumedAt) {
        ConsumptionResult result = jdbc.queryForObject(
                sql.load(CouponSqlPaths.CONSUME),
                new MapSqlParameterSource()
                        .addValue("orderId", orderId)
                        .addValue("couponId", couponId)
                        .addValue("consumedAt", consumedAt, Types.TIMESTAMP_WITH_TIMEZONE),
                (rs, rowNum) -> new ConsumptionResult(
                        rs.getInt("claimed_reservations"),
                        rs.getInt("updated_coupons")
                )
        );
        return result == null ? new ConsumptionResult(0, 0) : result;
    }

    @Override
    public int releaseForOrder(long orderId, OffsetDateTime releasedAt) {
        return jdbc.update(
                sql.load(CouponSqlPaths.RELEASE_FOR_ORDER),
                new MapSqlParameterSource()
                        .addValue("orderId", orderId)
                        .addValue("releasedAt", releasedAt, Types.TIMESTAMP_WITH_TIMEZONE)
        );
    }

    private static MapSqlParameterSource couponParameters(NewCoupon coupon) {
        return commonCouponParameters(
                coupon.code(), coupon.name(), coupon.discountType().name(),
                coupon.discountValue(), coupon.appliesTo().name(),
                coupon.studentDiscount(), coupon.validFrom(), coupon.validTo(),
                coupon.usageLimit(), coupon.perMemberLimit()
        );
    }

    private static MapSqlParameterSource couponParameters(CouponUpdate coupon) {
        return commonCouponParameters(
                null, coupon.name(), coupon.discountType().name(),
                coupon.discountValue(), coupon.appliesTo().name(),
                coupon.studentDiscount(), coupon.validFrom(), coupon.validTo(),
                coupon.usageLimit(), coupon.perMemberLimit()
        );
    }

    private static MapSqlParameterSource commonCouponParameters(
            String code,
            String name,
            String discountType,
            java.math.BigDecimal discountValue,
            String appliesTo,
            boolean studentDiscount,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            Integer usageLimit,
            int perMemberLimit
    ) {
        return new MapSqlParameterSource()
                .addValue("code", code, Types.VARCHAR)
                .addValue("name", name, Types.VARCHAR)
                .addValue("discountType", discountType, Types.VARCHAR)
                .addValue("discountValue", discountValue, Types.NUMERIC)
                .addValue("appliesTo", appliesTo, Types.VARCHAR)
                .addValue("studentDiscount", studentDiscount, Types.BOOLEAN)
                .addValue("validFrom", validFrom, Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("validTo", validTo, Types.TIMESTAMP_WITH_TIMEZONE)
                .addValue("usageLimit", usageLimit, Types.INTEGER)
                .addValue("perMemberLimit", perMemberLimit, Types.INTEGER);
    }
}
