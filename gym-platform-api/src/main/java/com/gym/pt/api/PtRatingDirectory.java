package com.gym.pt.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PtRatingDirectory {
    Optional<PtRatingSubjectRef> findTrainerByCode(String trainerCode);

    Optional<PtRatingSubjectRef> findTrainerByStaffId(long staffId);

    List<PtRatingSubjectRef> findTrainersByIds(Collection<Long> trainerIds);

    Optional<CompletedPtSessionRef> findCompletedSession(
            String bookingCode,
            long memberId,
            String trainerCode
    );
}
