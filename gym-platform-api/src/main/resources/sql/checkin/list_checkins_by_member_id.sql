SELECT
    member_id,
    branch_id,
    membership_id,
    checkin_type,
    checkin_time,
    checkin_date,
    result,
    denied_reason,
    device_id,
    count(*) OVER() AS total_count
FROM checkin.checkin_log
WHERE member_id = :memberId
ORDER BY checkin_time DESC, id DESC
LIMIT :size OFFSET :offset
