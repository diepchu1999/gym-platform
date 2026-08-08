-- P6.D3: one payment order may own one payable massage booking.

ALTER TABLE massage.massage_booking
    ADD COLUMN payment_order_id BIGINT; -- logical ref -> payment.customer_order

CREATE UNIQUE INDEX ux_massage_booking_payment_order
    ON massage.massage_booking(payment_order_id)
    WHERE payment_order_id IS NOT NULL;
