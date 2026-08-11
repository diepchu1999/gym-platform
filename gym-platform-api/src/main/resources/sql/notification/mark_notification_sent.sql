UPDATE notification.notification_message
SET status = 'SENT',
    sent_at = :sentAt
WHERE message_code = :notificationCode
  AND status = 'PENDING'
  AND sent_at IS NULL
  AND failed_at IS NULL
