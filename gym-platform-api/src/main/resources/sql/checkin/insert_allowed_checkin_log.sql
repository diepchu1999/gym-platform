INSERT INTO checkin.checkin_log (
    member_id,
    branch_id,
    membership_id,
    checkin_type,
    checkin_time,
    checkin_date,
    result,
    denied_reason,
    device_id
) VALUES (
    :memberId,
    :branchId,
    :membershipId,
    :checkinType,
    :checkinTime,
    :checkinDate,
    :result,
    :deniedReason,
    :deviceId
)
ON CONFLICT DO NOTHING
RETURNING id
