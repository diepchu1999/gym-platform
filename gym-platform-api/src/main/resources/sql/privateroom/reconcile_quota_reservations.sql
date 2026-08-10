SELECT quota.id AS quota_id,
       quota.member_id,
       quota.year_month,
       quota.reserved_minutes AS counter_reserved_minutes,
       COALESCE(sum(reservation.reserved_minutes)
                    FILTER (WHERE reservation.status = 'HELD'), 0)
           AS held_reservation_minutes,
       COALESCE(sum(reservation.reserved_minutes)
                    FILTER (
                        WHERE reservation.status = 'HELD'
                          AND reservation.expires_at > now()
                    ), 0)
           AS unexpired_reservation_minutes,
       quota.reserved_minutes
           - COALESCE(sum(reservation.reserved_minutes)
                          FILTER (WHERE reservation.status = 'HELD'), 0)
           AS difference
FROM privateroom.private_room_quota quota
LEFT JOIN privateroom.private_room_quota_reservation reservation
       ON reservation.quota_id = quota.id
GROUP BY quota.id,
         quota.member_id,
         quota.year_month,
         quota.reserved_minutes
HAVING quota.reserved_minutes
       <> COALESCE(sum(reservation.reserved_minutes)
                       FILTER (WHERE reservation.status = 'HELD'), 0)
ORDER BY quota.year_month, quota.member_id
