-- P6.C3: one payment order may own one payable private-room booking.

ALTER TABLE privateroom.private_room_booking
    ADD COLUMN payment_order_id BIGINT; -- logical ref -> payment.customer_order

CREATE UNIQUE INDEX ux_private_room_booking_payment_order
    ON privateroom.private_room_booking(payment_order_id)
    WHERE payment_order_id IS NOT NULL;
