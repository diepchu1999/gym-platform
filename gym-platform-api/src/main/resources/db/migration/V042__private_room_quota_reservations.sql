-- P6.C2 private-room pricing snapshots and race-safe monthly quota reservations.

ALTER TABLE privateroom.private_room
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'VND';

ALTER TABLE privateroom.private_room_quota
    ADD COLUMN reserved_minutes INT NOT NULL DEFAULT 0,
    DROP CONSTRAINT private_room_quota_check,
    ADD CONSTRAINT ck_private_room_quota_counters CHECK (
        used_minutes >= 0
        AND reserved_minutes >= 0
        AND used_minutes + reserved_minutes <= total_minutes
    );

ALTER TABLE privateroom.private_room_booking
    RENAME COLUMN quota_used_minutes TO quota_minutes;

ALTER TABLE privateroom.private_room_booking
    ADD COLUMN member_id BIGINT NOT NULL, -- logical ref -> member.member
    ADD COLUMN private_room_quota_id BIGINT
        REFERENCES privateroom.private_room_quota(id),
    ADD COLUMN paid_minutes INT NOT NULL DEFAULT 0 CHECK (paid_minutes >= 0),
    ADD COLUMN hourly_price_snapshot NUMERIC(14,2) NOT NULL DEFAULT 0
        CHECK (hourly_price_snapshot >= 0),
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'VND',
    ADD COLUMN payment_hold_expires_at timestamptz,
    ADD COLUMN quota_restored_at timestamptz,
    ADD CONSTRAINT ck_private_room_booking_duration_split CHECK (
        duration_minutes = quota_minutes + paid_minutes
    ),
    ADD CONSTRAINT ck_private_room_booking_quota_reference CHECK (
        (quota_minutes = 0 AND private_room_quota_id IS NULL)
        OR (quota_minutes > 0 AND private_room_quota_id IS NOT NULL)
    );

CREATE INDEX ix_private_room_booking_member
    ON privateroom.private_room_booking(member_id, created_at DESC);

CREATE TABLE privateroom.private_room_quota_reservation (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id       BIGINT      NOT NULL UNIQUE, -- logical ref -> booking.booking
    quota_id         BIGINT      NOT NULL
        REFERENCES privateroom.private_room_quota(id),
    reserved_minutes INT         NOT NULL CHECK (reserved_minutes > 0),
    expires_at       timestamptz NOT NULL,
    status           VARCHAR(15) NOT NULL DEFAULT 'HELD'
        CHECK (status IN ('HELD','CONSUMED','RELEASED')),
    consumed_at      timestamptz,
    released_at      timestamptz,
    created_at       timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_private_room_quota_reservation_flow CHECK (
        (status = 'HELD' AND consumed_at IS NULL AND released_at IS NULL)
        OR (status = 'CONSUMED' AND consumed_at IS NOT NULL AND released_at IS NULL)
        OR (status = 'RELEASED' AND consumed_at IS NULL AND released_at IS NOT NULL)
    )
);

CREATE INDEX ix_private_room_quota_reservation_expiry
    ON privateroom.private_room_quota_reservation(expires_at, id)
    WHERE status = 'HELD';

SELECT public.apply_updated_at_triggers();
