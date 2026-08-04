package com.gym.payment.adapter.out.persistence;

import com.gym.payment.application.port.out.WritePaymentPort;
import com.gym.shared.sql.SqlLoader;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
class PaymentWriteAdapter implements WritePaymentPort {
    private final NamedParameterJdbcTemplate jdbc;
    private final SqlLoader sql;

    PaymentWriteAdapter(NamedParameterJdbcTemplate jdbc, SqlLoader sql) {
        this.jdbc = jdbc;
        this.sql = sql;
    }

    @Override
    public Optional<InsertedPayment> insertPending(NewPayment payment) {
        List<InsertedPayment> inserted = jdbc.query(
                sql.load(PaymentSqlPaths.INSERT_PENDING),
                new MapSqlParameterSource()
                        .addValue("orderId", payment.orderId())
                        .addValue("paymentMethod", payment.method().name())
                        .addValue("provider", payment.provider())
                        .addValue("idempotencyKey", payment.idempotencyKey())
                        .addValue("amount", payment.amount())
                        .addValue("currency", payment.currency()),
                (rs, rowNum) -> new InsertedPayment(
                        rs.getLong("id"),
                        rs.getString("payment_code")
                )
        );
        return inserted.stream().findFirst();
    }

    @Override
    public int markPendingPaid(String paymentCode, OffsetDateTime paidAt) {
        return jdbc.update(
                sql.load(PaymentSqlPaths.MARK_PENDING_PAID),
                new MapSqlParameterSource()
                        .addValue("paymentCode", paymentCode)
                        .addValue("paidAt", paidAt)
        );
    }

    @Override
    public int markOnlinePendingPaid(
            String paymentCode,
            String provider,
            String providerTransactionId,
            OffsetDateTime paidAt
    ) {
        return completeOnline(
                PaymentSqlPaths.MARK_ONLINE_PENDING_PAID,
                paymentCode,
                provider,
                providerTransactionId,
                paidAt
        );
    }

    @Override
    public int markOnlinePendingFailed(
            String paymentCode,
            String provider,
            String providerTransactionId
    ) {
        return completeOnline(
                PaymentSqlPaths.MARK_ONLINE_PENDING_FAILED,
                paymentCode,
                provider,
                providerTransactionId,
                null
        );
    }

    @Override
    public int markOnlinePendingExpired(
            String paymentCode,
            String provider,
            String providerTransactionId
    ) {
        return completeOnline(
                PaymentSqlPaths.MARK_ONLINE_PENDING_EXPIRED,
                paymentCode,
                provider,
                providerTransactionId,
                null
        );
    }

    private int completeOnline(
            String sqlPath,
            String paymentCode,
            String provider,
            String providerTransactionId,
            OffsetDateTime paidAt
    ) {
        return jdbc.update(
                sql.load(sqlPath),
                new MapSqlParameterSource()
                        .addValue("paymentCode", paymentCode)
                        .addValue("provider", provider)
                        .addValue("providerTransactionId", providerTransactionId)
                        .addValue("paidAt", paidAt)
        );
    }
}
