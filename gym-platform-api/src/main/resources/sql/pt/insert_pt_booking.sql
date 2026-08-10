INSERT INTO pt.pt_booking (
    booking_id,
    trainer_id,
    pt_session_pass_id,
    trainer_tier_id,
    duration_minutes,
    price,
    currency
)
VALUES (
    :bookingId,
    :trainerId,
    :ptSessionPassId,
    :trainerTierId,
    :durationMinutes,
    :price,
    :currency
)
RETURNING id
