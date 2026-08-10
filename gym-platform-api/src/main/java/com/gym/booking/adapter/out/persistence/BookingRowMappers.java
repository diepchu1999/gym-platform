package com.gym.booking.adapter.out.persistence;

import com.gym.booking.api.BookingRef;
import com.gym.booking.application.port.out.ReadBookingPort;
import com.gym.booking.application.port.out.WriteBookingLifecyclePort;
import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingCancellationOrigin;
import com.gym.booking.domain.BookingEventType;
import com.gym.booking.domain.BookingHoldStatus;
import com.gym.booking.domain.Booking;
import com.gym.booking.domain.BookingPaymentStatus;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingQuotaType;
import com.gym.booking.domain.BookingResourceType;
import com.gym.booking.domain.BookingStatus;
import com.gym.booking.domain.BookingType;
import com.gym.shared.persistence.Rows;
import org.springframework.jdbc.core.RowMapper;

final class BookingRowMappers {
    static final RowMapper<BookingRef> BOOKING_REF = (rs, rowNum) -> new BookingRef(
            Rows.longValue(rs, "id"),
            Rows.string(rs, "booking_code"),
            Rows.string(rs, "status")
    );

    static final RowMapper<Booking> BOOKING = (rs, rowNum) -> new Booking(
            Rows.longValue(rs, "id"),
            Rows.string(rs, "booking_code"),
            BookingType.valueOf(Rows.string(rs, "booking_type")),
            Rows.longValue(rs, "member_id"),
            Rows.longValue(rs, "branch_id"),
            BookingPeriod.of(
                    Rows.dateTime(rs, "start_time"),
                    Rows.dateTime(rs, "end_time")
            ),
            BookingStatus.valueOf(Rows.string(rs, "status")),
            paymentStatus(Rows.string(rs, "payment_status")),
            quotaType(Rows.string(rs, "used_quota_type")),
            Rows.bigDecimal(rs, "used_quota_amount"),
            Rows.dateTime(rs, "customer_confirmation_deadline"),
            Rows.dateTime(rs, "no_show_at"),
            Rows.longValue(rs, "version")
    );

    static final RowMapper<WriteBookingLifecyclePort.TransitionedBooking> TRANSITIONED =
            (rs, rowNum) -> new WriteBookingLifecyclePort.TransitionedBooking(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "booking_code"),
                    BookingStatus.valueOf(Rows.string(rs, "status"))
            );

    static final RowMapper<WriteBookingLifecyclePort.AutomatedBooking> AUTOMATED =
            (rs, rowNum) -> new WriteBookingLifecyclePort.AutomatedBooking(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "booking_code"),
                    BookingType.valueOf(Rows.string(rs, "booking_type")),
                    Rows.longValue(rs, "member_id"),
                    Rows.longValue(rs, "branch_id"),
                    BookingStatus.valueOf(Rows.string(rs, "status")),
                    paymentStatus(Rows.string(rs, "payment_status")),
                    quotaType(Rows.string(rs, "used_quota_type")),
                    Rows.bigDecimal(rs, "used_quota_amount"),
                    Rows.dateTime(rs, "start_time"),
                    Rows.dateTime(rs, "end_time")
            );

    static final RowMapper<ReadBookingPort.BookingDetailSource> BOOKING_DETAIL =
            (rs, rowNum) -> new ReadBookingPort.BookingDetailSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "booking_code"),
                    BookingType.valueOf(Rows.string(rs, "booking_type")),
                    Rows.longValue(rs, "member_id"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.dateTime(rs, "start_time"),
                    Rows.dateTime(rs, "end_time"),
                    BookingStatus.valueOf(Rows.string(rs, "status")),
                    paymentStatus(Rows.string(rs, "payment_status")),
                    quotaType(Rows.string(rs, "used_quota_type")),
                    Rows.bigDecimal(rs, "used_quota_amount"),
                    cancellationOrigin(Rows.string(rs, "cancelled_by")),
                    Rows.string(rs, "cancellation_reason"),
                    Rows.dateTime(rs, "customer_confirmation_deadline"),
                    Rows.dateTime(rs, "no_show_at"),
                    Rows.dateTime(rs, "created_at"),
                    Rows.dateTime(rs, "updated_at")
            );

    static final RowMapper<ReadBookingPort.BookingListSource> BOOKING_LIST =
            (rs, rowNum) -> new ReadBookingPort.BookingListSource(
                    Rows.longValue(rs, "id"),
                    Rows.string(rs, "booking_code"),
                    BookingType.valueOf(Rows.string(rs, "booking_type")),
                    Rows.longValue(rs, "member_id"),
                    Rows.longValue(rs, "branch_id"),
                    Rows.dateTime(rs, "start_time"),
                    Rows.dateTime(rs, "end_time"),
                    BookingStatus.valueOf(Rows.string(rs, "status")),
                    paymentStatus(Rows.string(rs, "payment_status")),
                    Rows.dateTime(rs, "hold_expires_at"),
                    Rows.dateTime(rs, "created_at")
            );

    static final RowMapper<ReadBookingPort.ResourceSlotSource> RESOURCE_SLOT =
            (rs, rowNum) -> new ReadBookingPort.ResourceSlotSource(
                    Rows.longValue(rs, "booking_id"),
                    BookingResourceType.valueOf(Rows.string(rs, "resource_type")),
                    Rows.longValue(rs, "resource_id"),
                    Rows.dateTime(rs, "start_time"),
                    Rows.dateTime(rs, "end_time"),
                    Rows.dateTime(rs, "released_at")
            );

    static final RowMapper<ReadBookingPort.HoldSource> HOLD =
            (rs, rowNum) -> new ReadBookingPort.HoldSource(
                    Rows.dateTime(rs, "expires_at"),
                    BookingHoldStatus.valueOf(Rows.string(rs, "status")),
                    Rows.dateTime(rs, "created_at")
            );

    static final RowMapper<ReadBookingPort.EventSource> EVENT =
            (rs, rowNum) -> new ReadBookingPort.EventSource(
                    BookingEventType.valueOf(Rows.string(rs, "event_type")),
                    actorType(Rows.string(rs, "actor_type")),
                    Rows.string(rs, "note"),
                    Rows.dateTime(rs, "created_at")
            );

    private BookingRowMappers() {
    }

    private static BookingPaymentStatus paymentStatus(String value) {
        return value == null ? null : BookingPaymentStatus.valueOf(value);
    }

    private static BookingQuotaType quotaType(String value) {
        return value == null ? null : BookingQuotaType.valueOf(value);
    }

    private static BookingCancellationOrigin cancellationOrigin(String value) {
        return value == null ? null : BookingCancellationOrigin.valueOf(value);
    }

    private static BookingActorType actorType(String value) {
        return value == null ? null : BookingActorType.valueOf(value);
    }
}
