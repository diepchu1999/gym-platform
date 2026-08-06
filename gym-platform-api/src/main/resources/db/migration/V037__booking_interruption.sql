-- BR-055..BR-059: booking interruption journal and explicit ABORTED terminal state.

ALTER TABLE booking.booking
    DROP CONSTRAINT booking_status_check;

ALTER TABLE booking.booking
    ADD CONSTRAINT booking_status_check CHECK (status IN (
        'DRAFT',
        'PENDING_PAYMENT',
        'CONFIRMED',
        'WAITING_CUSTOMER_CONFIRMATION',
        'CHECKED_IN',
        'IN_PROGRESS',
        'COMPLETED',
        'ABORTED',
        'CANCELLED',
        'NO_SHOW',
        'EXPIRED',
        'REFUNDED'
    ));

CREATE SEQUENCE booking.booking_interruption_code_seq;

CREATE TABLE booking.booking_interruption (
    id                           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    interruption_code            VARCHAR(30) NOT NULL UNIQUE
        DEFAULT ('INT-' || to_char(nextval('booking.booking_interruption_code_seq'), 'FM000000')),
    booking_id                    BIGINT NOT NULL
        REFERENCES booking.booking(id) ON DELETE CASCADE,
    reason                        VARCHAR(50) NOT NULL CHECK (reason IN (
        'STAFF_NEGLIGENCE_SERIOUS_INJURY',
        'FACILITY_INCIDENT',
        'TRAINER_EMERGENCY',
        'CUSTOMER_REQUEST',
        'OTHER'
    )),
    resolution                    VARCHAR(30) NOT NULL CHECK (resolution IN (
        'RESOURCE_REASSIGNED',
        'COMPENSATION_PENDING',
        'REFUND_PENDING',
        'NONE'
    )),
    approval_status               VARCHAR(20) NOT NULL CHECK (approval_status IN (
        'NOT_REQUIRED',
        'PENDING_APPROVAL',
        'APPROVED',
        'REJECTED'
    )),
    restoration_eligible          BOOLEAN NOT NULL,
    refund_eligible               BOOLEAN NOT NULL,
    quota_restoration_eligible    BOOLEAN NOT NULL,
    previous_resource_type        VARCHAR(20),
    previous_resource_id          BIGINT,
    replacement_resource_type     VARCHAR(20),
    replacement_resource_id       BIGINT,
    created_by_staff_id            BIGINT NOT NULL,
    occurred_at                    timestamptz NOT NULL,
    created_at                     timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_interruption_previous_resource_pair CHECK (
        (previous_resource_type IS NULL) = (previous_resource_id IS NULL)
    ),
    CONSTRAINT ck_interruption_replacement_resource_pair CHECK (
        (replacement_resource_type IS NULL) = (replacement_resource_id IS NULL)
    ),
    CONSTRAINT ck_interruption_resource_types CHECK (
        previous_resource_type IS NULL OR previous_resource_type IN (
            'TRAINER', 'PRIVATE_ROOM', 'MASSAGE_ROOM', 'MASSAGE_STAFF'
        )
    ),
    CONSTRAINT ck_interruption_replacement_resource_types CHECK (
        replacement_resource_type IS NULL OR replacement_resource_type IN (
            'TRAINER', 'PRIVATE_ROOM', 'MASSAGE_ROOM', 'MASSAGE_STAFF'
        )
    ),
    CONSTRAINT ck_interruption_resolution_resources CHECK (
        (resolution = 'RESOURCE_REASSIGNED'
            AND previous_resource_id IS NOT NULL
            AND replacement_resource_id IS NOT NULL)
        OR
        (resolution <> 'RESOURCE_REASSIGNED'
            AND previous_resource_id IS NULL
            AND replacement_resource_id IS NULL)
    ),
    CONSTRAINT ck_interruption_approval_flow CHECK (
        (resolution = 'REFUND_PENDING'
            AND approval_status IN ('PENDING_APPROVAL', 'APPROVED', 'REJECTED'))
        OR
        (resolution <> 'REFUND_PENDING' AND approval_status = 'NOT_REQUIRED')
    )
);

ALTER SEQUENCE booking.booking_interruption_code_seq
    OWNED BY booking.booking_interruption.interruption_code;

CREATE INDEX ix_booking_interruption_booking_occurred
    ON booking.booking_interruption(booking_id, occurred_at DESC);
