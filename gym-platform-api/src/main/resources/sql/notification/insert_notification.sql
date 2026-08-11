INSERT INTO notification.notification_message (
    branch_id,
    member_id,
    channel,
    template_code,
    payload,
    scheduled_at
) VALUES (
    :branchId,
    :memberId,
    :channel,
    :templateCode,
    CAST(:payload AS jsonb),
    :scheduledAt
)
RETURNING message_code, scheduled_at
