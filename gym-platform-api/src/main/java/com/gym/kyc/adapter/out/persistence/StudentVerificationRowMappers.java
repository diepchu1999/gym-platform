package com.gym.kyc.adapter.out.persistence;

import com.gym.kyc.domain.StudentVerification;
import com.gym.kyc.domain.StudentVerificationStatus;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class StudentVerificationRowMappers {
    static final RowMapper<StudentVerification> STUDENT_VERIFICATION = (rs, rowNum) ->
            StudentVerification.of(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "verification_code"),
                    Rows.longValue(rs, "member_id"),
                    Rows.string(rs, "school_name"),
                    Rows.string(rs, "student_card_image_key"),
                    StudentVerificationStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "expired_at"),
                    Rows.longOrNull(rs, "reviewed_by"),
                    Rows.dateTime(rs, "reviewed_at"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    private StudentVerificationRowMappers() {
    }
}
