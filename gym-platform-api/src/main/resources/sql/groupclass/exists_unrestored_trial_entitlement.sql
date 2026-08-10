SELECT EXISTS (
    SELECT 1
    FROM groupclass.class_booking
    WHERE member_id = :memberId
      AND class_pass_id IS NULL
      AND entitlement_restored_at IS NULL
)
