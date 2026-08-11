package com.gym.rating.application.service;

import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.member.domain.MemberStatus;
import com.gym.pt.api.CompletedPtSessionRef;
import com.gym.pt.api.PtRatingDirectory;
import com.gym.rating.api.SubmitPtRatingRequest;
import com.gym.rating.application.port.out.ReadRatingPort;
import com.gym.rating.application.port.out.WriteRatingPort;
import com.gym.shared.error.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RatingSubmissionServiceTests {
    private static final MemberRef MEMBER = new MemberRef(
            10L,
            "MEM-000001",
            "Member One",
            "0900000001",
            20L,
            MemberStatus.ACTIVE
    );
    private static final CompletedPtSessionRef SESSION = new CompletedPtSessionRef(
            30L,
            "BKG-000001",
            MEMBER.id(),
            20L,
            40L,
            "PTR-000001",
            OffsetDateTime.parse("2026-08-10T03:00:00Z")
    );

    private PtRatingDirectory ptRatings;
    private WriteRatingPort writePort;
    private RatingSubmissionService service;

    @BeforeEach
    void setUp() {
        MemberDirectory members = mock(MemberDirectory.class);
        ptRatings = mock(PtRatingDirectory.class);
        writePort = mock(WriteRatingPort.class);
        service = new RatingSubmissionService(members, ptRatings, writePort);
        when(members.findRefByCode(MEMBER.code())).thenReturn(Optional.of(MEMBER));
        when(ptRatings.findCompletedSession(
                SESSION.bookingCode(), MEMBER.id(), SESSION.trainerCode()
        )).thenReturn(Optional.of(SESSION));
    }

    @Test
    void submitsPtRatingWithServerEnforcedAnonymousAuthor() {
        when(writePort.insertPtRating(any())).thenAnswer(invocation -> {
            WriteRatingPort.NewPtRating input = invocation.getArgument(0);
            return new ReadRatingPort.RatingSource(
                    50L,
                    input.trainerId(),
                    input.authorMemberId(),
                    input.bookingId(),
                    input.rating(),
                    input.comment(),
                    input.authorVisibleToSubject(),
                    SESSION.completedAt().plusMinutes(1)
            );
        });

        var result = service.submitPtRating(request());

        assertEquals(5, result.rating());
        assertEquals("Helpful trainer", result.comment());
        assertFalse(result.authorVisibleToSubject());
    }

    @Test
    void rejectsRatingWhenPtModuleCannotConfirmExactCompletedSession() {
        when(ptRatings.findCompletedSession(
                SESSION.bookingCode(), MEMBER.id(), SESSION.trainerCode()
        )).thenReturn(Optional.empty());

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.submitPtRating(request())
        );

        assertEquals(
                "A PT rating requires a completed booking for member MEM-000001 "
                        + "with trainer PTR-000001",
                exception.getMessage()
        );
    }

    @Test
    void translatesDuplicateCompletedBookingIntoConflict() {
        SQLException sql = new SQLException(
                "duplicate key violates unique constraint ux_rating_pt_booking_once",
                "23505"
        );
        when(writePort.insertPtRating(any())).thenThrow(
                new DataIntegrityViolationException("duplicate", sql)
        );

        DomainException exception = assertThrows(
                DomainException.class,
                () -> service.submitPtRating(request())
        );

        assertEquals("PT booking has already been rated: BKG-000001", exception.getMessage());
    }

    private static SubmitPtRatingRequest request() {
        return new SubmitPtRatingRequest(
                SESSION.bookingCode(),
                MEMBER.code(),
                SESSION.trainerCode(),
                5,
                "  Helpful trainer  "
        );
    }
}
