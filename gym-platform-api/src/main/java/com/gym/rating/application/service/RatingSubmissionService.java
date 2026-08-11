package com.gym.rating.application.service;

import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.pt.api.CompletedPtSessionRef;
import com.gym.pt.api.PtRatingDirectory;
import com.gym.rating.api.PtRatingRef;
import com.gym.rating.api.RatingSubmission;
import com.gym.rating.api.SubmitPtRatingRequest;
import com.gym.rating.application.port.out.ReadRatingPort;
import com.gym.rating.application.port.out.WriteRatingPort;
import com.gym.rating.domain.RatingPolicy;
import com.gym.rating.domain.RatingSubjectType;
import com.gym.shared.error.DomainException;
import com.gym.shared.persistence.SqlErrors;
import com.gym.shared.validation.Validations;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class RatingSubmissionService implements RatingSubmission {
    private static final String PT_BOOKING_ONCE = "ux_rating_pt_booking_once";

    private final MemberDirectory memberDirectory;
    private final PtRatingDirectory ptRatingDirectory;
    private final WriteRatingPort writePort;

    RatingSubmissionService(
            MemberDirectory memberDirectory,
            PtRatingDirectory ptRatingDirectory,
            WriteRatingPort writePort
    ) {
        this.memberDirectory = memberDirectory;
        this.ptRatingDirectory = ptRatingDirectory;
        this.writePort = writePort;
    }

    @Override
    @Transactional
    public PtRatingRef submitPtRating(SubmitPtRatingRequest request) {
        if (request == null) {
            throw DomainException.validation("rating request is required");
        }
        String bookingCode = Validations.requireText(request.bookingCode(), "bookingCode");
        String memberCode = Validations.requireText(request.memberCode(), "memberCode");
        String trainerCode = Validations.requireText(request.trainerCode(), "trainerCode");
        int score = RatingPolicy.requireScore(request.rating());
        String comment = Validations.trimToNull(request.comment());

        MemberRef member = memberDirectory.findRefByCode(memberCode)
                .orElseThrow(() -> DomainException.validation(
                        "memberCode not found: " + memberCode
                ));
        CompletedPtSessionRef session = ptRatingDirectory.findCompletedSession(
                        bookingCode,
                        member.id(),
                        trainerCode
                )
                .orElseThrow(() -> DomainException.validation(
                        "A PT rating requires a completed booking for member "
                                + memberCode + " with trainer " + trainerCode
                ));

        boolean visible = RatingPolicy.authorVisibleToSubject(RatingSubjectType.PT);
        ReadRatingPort.RatingSource created;
        try {
            created = writePort.insertPtRating(new WriteRatingPort.NewPtRating(
                    session.trainerId(),
                    member.id(),
                    session.bookingId(),
                    session.branchId(),
                    score,
                    comment,
                    visible
            ));
        } catch (DataIntegrityViolationException exception) {
            if (SqlErrors.mentionsConstraint(exception, PT_BOOKING_ONCE)) {
                throw DomainException.conflict(
                        "PT booking has already been rated: " + bookingCode
                );
            }
            throw exception;
        }
        return new PtRatingRef(
                session.bookingCode(),
                member.code(),
                session.trainerCode(),
                created.rating(),
                created.comment(),
                created.authorVisibleToSubject(),
                created.createdAt()
        );
    }
}
