package com.gym.crm.application.port.out;

import com.gym.crm.domain.CareTaskStatus;
import com.gym.crm.domain.CareTaskType;
import com.gym.crm.domain.CrmTicketPriority;
import com.gym.crm.domain.CrmTicketStatus;
import com.gym.crm.domain.LeadStatus;
import com.gym.shared.api.PageResponse;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface ReadCrmPort {
    Optional<LeadSource> findLeadByCode(String code);

    PageResponse<LeadSource> searchLeads(LeadSearchCriteria criteria);

    Optional<CareTaskSource> findCareTaskByCode(String code);

    PageResponse<CareTaskSource> searchCareTasks(CareTaskSearchCriteria criteria);

    Optional<CareNoteSource> findCareNoteByCode(String code);

    PageResponse<CareNoteSource> searchCareNotes(CareNoteSearchCriteria criteria);

    Optional<TicketSource> findTicketByCode(String code);

    PageResponse<TicketSource> searchTickets(TicketSearchCriteria criteria);

    record LeadSearchCriteria(
            long branchId,
            String keyword,
            LeadStatus status,
            Long assignedStaffId,
            int pageIndex,
            int size
    ) {
    }

    record CareTaskSearchCriteria(
            long branchId,
            Long memberId,
            Long leadId,
            CareTaskType taskType,
            CareTaskStatus status,
            Long assignedStaffId,
            int pageIndex,
            int size
    ) {
    }

    record CareNoteSearchCriteria(
            long branchId,
            long memberId,
            String noteType,
            int pageIndex,
            int size
    ) {
    }

    record TicketSearchCriteria(
            long branchId,
            String keyword,
            CrmTicketStatus status,
            CrmTicketPriority priority,
            Long assignedStaffId,
            int pageIndex,
            int size
    ) {
    }

    record LeadSource(
            long id,
            String code,
            long branchId,
            String fullName,
            String phone,
            String email,
            String source,
            String interestedService,
            LeadStatus status,
            Long assignedTo,
            OffsetDateTime nextFollowUpAt,
            Long convertedMemberId,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record CareTaskSource(
            long id,
            String taskCode,
            long branchId,
            Long memberId,
            Long leadId,
            String leadCode,
            CareTaskType taskType,
            Long assignedTo,
            String relatedBookingCode,
            OffsetDateTime dueAt,
            CareTaskStatus status,
            String result,
            String note,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }

    record CareNoteSource(
            long id,
            String noteCode,
            long branchId,
            long memberId,
            long authorStaffId,
            String noteType,
            String note,
            OffsetDateTime createdAt
    ) {
    }

    record TicketSource(
            long id,
            String ticketCode,
            Long memberId,
            long branchId,
            String category,
            CrmTicketPriority priority,
            CrmTicketStatus status,
            Long assignedTo,
            String description,
            String resolution,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
    }
}
