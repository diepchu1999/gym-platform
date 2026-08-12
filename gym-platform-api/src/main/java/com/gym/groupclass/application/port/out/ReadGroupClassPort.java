package com.gym.groupclass.application.port.out;

import com.gym.groupclass.domain.ClassSessionStatus;
import com.gym.groupclass.domain.ClassPass;
import com.gym.groupclass.api.GroupClassBookingEnrichmentRef;
import com.gym.groupclass.api.MemberClassPassEntitlementRef;
import com.gym.groupclass.api.GroupClassIncidentRef;
import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.List;

public interface ReadGroupClassPort {
    Optional<ClassTypeSource> findTypeByCode(String code);

    PageResponse<ClassTypeSource> searchTypes(TypeSearchCriteria criteria);

    Optional<ClassSessionSource> findSessionByCode(String code);

    Optional<ClassSessionSource> lockSessionByCode(String code);

    Optional<GroupClassIncidentRef> findIncidentByCode(String code);

    Optional<GroupClassIncidentRef> findIncidentBySessionId(long sessionId);

    List<GroupClassIncidentRef> findIncidentsByCodes(Collection<String> codes);

    PageResponse<ClassSessionSource> searchSessions(SessionSearchCriteria criteria);

    Optional<ClassPass> findPassByCode(String code);

    Optional<ClassPassProvisioningSource> findPassBySourceOrderId(long sourceOrderId);

    Optional<ClassBookingSource> findClassBookingByBookingId(long bookingId);

    List<GroupClassBookingEnrichmentRef> findBookingRefsByBookingIds(
            Collection<Long> bookingIds
    );

    List<MemberClassPassEntitlementRef> findActiveMemberPasses(
            long memberId,
            OffsetDateTime at
    );

    List<ClassBookingSource> listClassBookingsBySessionId(long sessionId);

    boolean existsUnrestoredTrialEntitlement(long memberId);

    record TypeSearchCriteria(String keyword, int pageIndex, int size) {
    }

    record SessionSearchCriteria(
            long branchId,
            String classTypeCode,
            ClassSessionStatus status,
            OffsetDateTime fromTime,
            OffsetDateTime toTime,
            int pageIndex,
            int size
    ) {
    }

    record ClassTypeSource(
            long id,
            String code,
            String name,
            String description,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record ClassSessionSource(
            long id,
            String code,
            long classTypeId,
            String classTypeCode,
            String classTypeName,
            long branchId,
            long roomId,
            long instructorId,
            OffsetDateTime startTime,
            OffsetDateTime endTime,
            int capacity,
            int bookedCount,
            ClassSessionStatus status,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record ClassBookingSource(
            long id,
            long bookingId,
            long classSessionId,
            String sessionCode,
            long memberId,
            Long classPassId,
            String classPassCode,
            OffsetDateTime entitlementRestoredAt,
            OffsetDateTime createdAt
    ) {
    }

    record ClassPassProvisioningSource(
            long id,
            String code,
            long memberId,
            int totalSessions,
            int remainingSessions,
            OffsetDateTime validFrom,
            OffsetDateTime validTo,
            String status,
            long sourceOrderId
    ) {
    }
}
