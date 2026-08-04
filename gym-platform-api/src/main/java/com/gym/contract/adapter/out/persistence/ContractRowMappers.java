package com.gym.contract.adapter.out.persistence;

import com.gym.contract.domain.Contract;
import com.gym.contract.domain.ContractStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class ContractRowMappers {
    static final RowMapper<Contract> CONTRACT = (rs, rowNum) -> Contract.of(
            Rows.longValue(rs, "id"),
            Rows.string(rs, "contract_code"),
            Rows.longValue(rs, "member_id"),
            Rows.longValue(rs, "package_plan_id"),
            Rows.longValue(rs, "sale_branch_id"),
            ContractStatus.valueOf(Rows.string(rs, "status")),
            Rows.dateTime(rs, "signed_at"),
            Rows.dateTime(rs, "effective_from"),
            Rows.dateTime(rs, "effective_to"),
            Rows.bigDecimal(rs, "total_amount"),
            Rows.string(rs, "currency"),
            Rows.string(rs, "document_url"),
            Rows.dateTime(rs, "created_at"),
            Rows.dateTime(rs, "updated_at")
    );

    private ContractRowMappers() {
    }
}
