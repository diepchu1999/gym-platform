package com.gym.payment.adapter.out.persistence;

import com.gym.payment.application.port.out.ReadPaymentPort;
import com.gym.payment.domain.Payment;
import com.gym.payment.domain.PaymentMethod;
import com.gym.payment.domain.PaymentStatus;
import com.gym.payment.domain.OrderType;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class PaymentRowMappers {
    static final RowMapper<ReadPaymentPort.PaymentSource> PAYMENT_SOURCE =
            (rs, rowNum) -> new ReadPaymentPort.PaymentSource(
                    new Payment(
                            Rows.longValue(rs, "id"),
                            Rows.string(rs, "payment_code"),
                            Rows.longValue(rs, "order_id"),
                            PaymentMethod.valueOf(Rows.string(rs, "payment_method")),
                            PaymentStatus.valueOf(Rows.string(rs, "payment_status")),
                            Rows.string(rs, "provider"),
                            Rows.string(rs, "provider_transaction_id"),
                            Rows.string(rs, "idempotency_key"),
                            Rows.bigDecimal(rs, "amount"),
                            Rows.string(rs, "currency"),
                            Rows.dateTime(rs, "paid_at"),
                            Rows.dateTime(rs, "created_at"),
                            Rows.dateTime(rs, "updated_at")
                    ),
                    Rows.string(rs, "order_code"),
                    OrderType.valueOf(Rows.string(rs, "order_type")),
                    Rows.longValue(rs, "branch_id"),
                    Rows.longOrNull(rs, "contract_id")
            );

    private PaymentRowMappers() {
    }
}
