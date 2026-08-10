UPDATE groupclass.class_pass
SET remaining_sessions = remaining_sessions + 1,
    status = CASE
        WHEN status = 'USED_UP'
             AND (valid_from IS NULL OR valid_from <= :restoredAt)
             AND (valid_to IS NULL OR valid_to > :restoredAt)
            THEN 'ACTIVE'
        WHEN status = 'USED_UP'
             AND valid_to IS NOT NULL
             AND valid_to <= :restoredAt
            THEN 'EXPIRED'
        ELSE status
    END
WHERE id = :passId
  AND remaining_sessions < total_sessions
