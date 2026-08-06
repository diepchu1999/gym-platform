-- P5 Booking Core: business-code default, slot release history, lifecycle
-- indexes, and branch-scoped read/gym-cancellation permissions.

CREATE SEQUENCE booking.booking_code_seq;

ALTER SEQUENCE booking.booking_code_seq
    OWNED BY booking.booking.booking_code;

ALTER TABLE booking.booking
    ALTER COLUMN booking_code
        SET DEFAULT ('BKG-' || to_char(nextval('booking.booking_code_seq'), 'FM000000')),
    ADD COLUMN customer_confirmation_deadline timestamptz;

ALTER TABLE booking.booking_resource_slot
    ADD COLUMN released_at timestamptz;

ALTER TABLE booking.booking_resource_slot
    DROP CONSTRAINT ex_resource_overlap;

ALTER TABLE booking.booking_resource_slot
    ADD CONSTRAINT ex_resource_overlap
        EXCLUDE USING gist (
            resource_type WITH =,
            resource_id WITH =,
            tstzrange(start_time, end_time) WITH &&
        )
        WHERE (released_at IS NULL);

CREATE INDEX ix_booking_type_start
    ON booking.booking(booking_type, start_time);

CREATE INDEX ix_booking_resource_calendar
    ON booking.booking_resource_slot(resource_type, resource_id, start_time)
    WHERE released_at IS NULL;

CREATE INDEX ix_booking_hold_held_expiry
    ON booking.booking_hold(expires_at, booking_id)
    WHERE status = 'HELD';

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('BOOKING_VIEW', 'booking', 'View bookings and booking calendars'),
    ('BOOKING_CANCEL_GYM', 'booking', 'Cancel bookings on behalf of the gym')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'BOOKING_VIEW'),
          ('OPERATION_MANAGER', 'BOOKING_VIEW'),
          ('BRANCH_MANAGER', 'BOOKING_VIEW'),
          ('RECEPTIONIST', 'BOOKING_VIEW'),
          ('CUSTOMER_CARE', 'BOOKING_VIEW'),

          ('SUPER_ADMIN', 'BOOKING_CANCEL_GYM'),
          ('OPERATION_MANAGER', 'BOOKING_CANCEL_GYM'),
          ('BRANCH_MANAGER', 'BOOKING_CANCEL_GYM')
     ) AS grant_matrix(role_code, permission_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
