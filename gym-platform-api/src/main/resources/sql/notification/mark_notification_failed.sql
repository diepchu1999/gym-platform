UPDATE notification.notification_message
SET status = 'FAILED',
    failed_at = :failedAt,
    last_error = :failureReason,
    retry_count = retry_count + 1
WHERE message_code = :notificationCode
  AND status = 'PENDING'
  AND sent_at IS NULL
  AND failed_at IS NULL
