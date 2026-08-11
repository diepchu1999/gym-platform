SELECT id,
       message_code,
       branch_id,
       member_id,
       channel,
       template_code,
       payload::text AS payload,
       status,
       scheduled_at,
       sent_at,
       failed_at,
       retry_count,
       last_error,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM notification.notification_message
WHERE branch_id = :branchId
  AND (:memberId IS NULL OR member_id = :memberId)
  AND (:channel IS NULL OR channel = :channel)
  AND (:status IS NULL OR status = :status)
  AND (:scheduledFrom IS NULL OR scheduled_at >= :scheduledFrom)
  AND (:scheduledTo IS NULL OR scheduled_at <= :scheduledTo)
ORDER BY scheduled_at DESC, id DESC
LIMIT :limit OFFSET :offset
