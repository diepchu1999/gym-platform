package com.gym.booking.application.service;

import com.gym.booking.application.port.in.BookingLifecycleAutomationUseCase;
import com.gym.booking.application.port.out.WriteBookingLifecyclePort;
import com.gym.booking.application.port.out.WriteBookingPort;
import com.gym.booking.domain.BookingActorType;
import com.gym.booking.domain.BookingEventType;
import com.gym.booking.domain.BookingNoShowPolicy;
import com.gym.booking.domain.BookingPeriod;
import com.gym.booking.domain.BookingResource;
import com.gym.messaging.api.OutboxRecorder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
class BookingLifecycleAutomationService implements BookingLifecycleAutomationUseCase {
    private final WriteBookingLifecyclePort lifecyclePort;
    private final WriteBookingPort writeBookingPort;
    private final OutboxRecorder outboxRecorder;
    private final Clock clock;
    private final int batchSize;

    BookingLifecycleAutomationService(
            WriteBookingLifecyclePort lifecyclePort,
            WriteBookingPort writeBookingPort,
            OutboxRecorder outboxRecorder,
            Clock clock,
            @Value("${booking.lifecycle.batch-size:100}") int batchSize
    ) {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("booking.lifecycle.batch-size must be positive");
        }
        this.lifecyclePort = lifecyclePort;
        this.writeBookingPort = writeBookingPort;
        this.outboxRecorder = outboxRecorder;
        this.clock = clock;
        this.batchSize = batchSize;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void expireOverlappingHolds(
            BookingPeriod period,
            List<BookingResource> resources,
            OffsetDateTime expiredAt
    ) {
        recordExpired(lifecyclePort.expireOverlappingHolds(
                period,
                resources,
                expiredAt,
                batchSize
        ), expiredAt, "LAZY_CLEANUP");
    }

    @Override
    @Transactional
    public int expireNextHoldBatch() {
        OffsetDateTime expiredAt = OffsetDateTime.now(clock);
        List<WriteBookingLifecyclePort.AutomatedBooking> expired =
                lifecyclePort.expireNextHoldBatch(expiredAt, batchSize);
        recordExpired(expired, expiredAt, "SCHEDULER");
        return expired.size();
    }

    @Override
    @Transactional
    public int markNextNoShowBatch() {
        OffsetDateTime noShowAt = OffsetDateTime.now(clock);
        List<WriteBookingLifecyclePort.AutomatedBooking> noShows =
                lifecyclePort.markNextNoShowBatch(
                        noShowAt,
                        BookingNoShowPolicy.LATE_ARRIVAL_LIMIT.toSeconds(),
                        batchSize
                );
        for (WriteBookingLifecyclePort.AutomatedBooking booking : noShows) {
            writeBookingPort.insertEvent(new WriteBookingPort.NewBookingEvent(
                    booking.id(),
                    BookingEventType.NO_SHOW,
                    BookingActorType.SYSTEM,
                    null,
                    "No-show deadline reached; no restoration is eligible"
            ));
            Map<String, Object> payload = basePayload(booking);
            payload.put("noShowAt", noShowAt.toString());
            payload.put("restorationEligible", false);
            payload.put("refundEligible", false);
            payload.put("quotaRestorationEligible", false);
            outboxRecorder.record(
                    "booking",
                    booking.id(),
                    "BookingNoShowRecorded",
                    payload
            );
        }
        return noShows.size();
    }

    private void recordExpired(
            List<WriteBookingLifecyclePort.AutomatedBooking> expired,
            OffsetDateTime expiredAt,
            String source
    ) {
        for (WriteBookingLifecyclePort.AutomatedBooking booking : expired) {
            writeBookingPort.insertEvent(new WriteBookingPort.NewBookingEvent(
                    booking.id(),
                    BookingEventType.EXPIRED,
                    BookingActorType.SYSTEM,
                    null,
                    "Unpaid booking hold expired via " + source
            ));
            Map<String, Object> payload = basePayload(booking);
            payload.put("expiredAt", expiredAt.toString());
            payload.put("source", source);
            outboxRecorder.record("booking", booking.id(), "BookingExpired", payload);
        }
    }

    private static Map<String, Object> basePayload(
            WriteBookingLifecyclePort.AutomatedBooking booking
    ) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("eventVersion", 1);
        payload.put("bookingCode", booking.code());
        payload.put("bookingType", booking.type().name());
        payload.put("memberId", booking.memberId());
        payload.put("branchId", booking.branchId());
        payload.put("startTime", booking.startTime().toString());
        payload.put("endTime", booking.endTime().toString());
        return payload;
    }
}
