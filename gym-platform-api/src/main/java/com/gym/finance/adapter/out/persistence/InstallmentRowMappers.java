package com.gym.finance.adapter.out.persistence;

import com.gym.finance.domain.InstallmentApplication;
import com.gym.finance.domain.InstallmentStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class InstallmentRowMappers {
    static final RowMapper<InstallmentApplication> INSTALLMENT =
            (rs, rowNum) -> new InstallmentApplication(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "application_code"),
                    Rows.longValue(rs, "order_id"),
                    Rows.string(rs, "provider"),
                    InstallmentStatus.valueOf(Rows.string(rs, "status")),
                    Rows.string(rs, "provider_application_code"),
                    Rows.bigDecimal(rs, "amount"),
                    Rows.dateTime(rs, "submitted_at"),
                    Rows.dateTime(rs, "approved_at"),
                    Rows.string(rs, "rejected_reason"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    private InstallmentRowMappers() {
    }
}
