INSERT INTO booking.booking (
    booking_type,
    member_id,
    branch_id,
    start_time,
    end_time,
    status,
    payment_status,
    used_quota_type,
    used_quota_amount
) VALUES (
    :bookingType,
    :memberId,
    :branchId,
    :startTime,
    :endTime,
    :status,
    :paymentStatus,
    :usedQuotaType,
    :usedQuotaAmount
)
RETURNING id, booking_code, created_at
