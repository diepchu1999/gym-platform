package com.gym.pt.application.service;

import com.gym.booking.api.BookingDirectory;
import com.gym.booking.api.BookingScheduleRef;
import com.gym.pt.api.CompletedPtSessionRef;
import com.gym.pt.api.PtRatingDirectory;
import com.gym.pt.api.PtRatingSubjectRef;
import com.gym.pt.application.port.out.ReadPtPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
class PtRatingDirectoryService implements PtRatingDirectory {
    private static final String PT_BOOKING_TYPE = "PT";
    private static final String COMPLETED_STATUS = "COMPLETED";

    private final ReadPtPort readPort;
    private final BookingDirectory bookingDirectory;

    PtRatingDirectoryService(
            ReadPtPort readPort,
            BookingDirectory bookingDirectory
    ) {
        this.readPort = readPort;
        this.bookingDirectory = bookingDirectory;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PtRatingSubjectRef> findTrainerByCode(String trainerCode) {
        return readPort.findTrainerByCode(trainerCode).map(PtRatingDirectoryService::toRef);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PtRatingSubjectRef> findTrainerByStaffId(long staffId) {
        return readPort.findTrainerByStaffId(staffId).map(PtRatingDirectoryService::toRef);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PtRatingSubjectRef> findTrainersByIds(Collection<Long> trainerIds) {
        return readPort.findTrainersByIds(trainerIds).stream()
                .map(PtRatingDirectoryService::toRef)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompletedPtSessionRef> findCompletedSession(
            String bookingCode,
            long memberId,
            String trainerCode
    ) {
        Optional<BookingScheduleRef> maybeBooking = bookingDirectory.findScheduleByCode(
                bookingCode
        );
        if (maybeBooking.isEmpty()) {
            return Optional.empty();
        }
        BookingScheduleRef booking = maybeBooking.get();
        if (!PT_BOOKING_TYPE.equals(booking.type())
                || !COMPLETED_STATUS.equals(booking.status())
                || booking.memberId() != memberId) {
            return Optional.empty();
        }
        return readPort.findPtBookingByBookingId(booking.id())
                .filter(ptBooking -> trainerCode.equals(ptBooking.trainerCode()))
                .filter(ptBooking -> ptBooking.memberId() == memberId)
                .filter(ptBooking -> ptBooking.completedByTrainerAt() != null)
                .map(ptBooking -> new CompletedPtSessionRef(
                        booking.id(),
                        booking.code(),
                        memberId,
                        booking.branchId(),
                        ptBooking.trainerId(),
                        ptBooking.trainerCode(),
                        ptBooking.completedByTrainerAt()
                ));
    }

    private static PtRatingSubjectRef toRef(ReadPtPort.TrainerProfileSource trainer) {
        return new PtRatingSubjectRef(
                trainer.id(),
                trainer.code(),
                trainer.staffId(),
                trainer.branchId()
        );
    }
}
