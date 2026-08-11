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
       updated_at
FROM notification.notification_message
WHERE message_code = :notificationCode
