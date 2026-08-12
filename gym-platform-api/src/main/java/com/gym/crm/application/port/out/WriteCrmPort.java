package com.gym.crm.application.port.out;

import com.gym.crm.domain.CareTaskType;
import com.gym.crm.domain.CrmTicketPriority;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface WriteCrmPort {
    InsertedResource createLead(NewLead lead);

    int markLeadContacted(String code);

    int markLeadInterested(String code);

    int markLeadVisited(String code);

    int markLeadTrialRegistered(String code);

    int convertLead(String code, long memberId);

    int markLeadLost(String code);

    InsertedResource createCareTask(NewCareTask task);

    Optional<InsertedResource> createNoShowCareTask(NewNoShowCareTask task);

    int startCareTask(String code);

    int completeCareTask(String code, String result);

    int cancelCareTask(String code);

    InsertedResource addCareNote(NewCareNote note);

    InsertedResource createTicket(NewTicket ticket);

    int assignTicket(String code, long assigneeStaffId);

    int startTicket(String code);

    int waitForCustomer(String code);

    int resumeTicket(String code);

    int resolveTicket(String code, String resolution);

    int closeTicket(String code);

    record NewLead(
            long branchId,
            String fullName,
            String phone,
            String email,
            String source,
            String interestedService,
            Long assignedTo,
            OffsetDateTime nextFollowUpAt
    ) {
    }

    record NewCareTask(
            long branchId,
            Long memberId,
            Long leadId,
            CareTaskType taskType,
            Long assignedTo,
            OffsetDateTime dueAt,
            String note
    ) {
    }

    record NewNoShowCareTask(
            long branchId,
            long memberId,
            long bookingId,
            String bookingCode,
            UUID sourceEventId,
            OffsetDateTime dueAt
    ) {
    }

    record NewCareNote(
            long branchId,
            long memberId,
            long authorStaffId,
            String noteType,
            String note
    ) {
    }

    record NewTicket(
            Long memberId,
            long branchId,
            String category,
            CrmTicketPriority priority,
            String description
    ) {
    }

    record InsertedResource(long id, String code) {
    }
}
