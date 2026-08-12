package com.gym.crm.application.service;

import com.gym.branch.api.BranchDirectory;
import com.gym.branch.api.BranchRef;
import com.gym.crm.application.port.out.ReadCrmPort;
import com.gym.crm.application.view.CareNoteDetail;
import com.gym.crm.application.view.CareTaskDetail;
import com.gym.crm.application.view.CrmTicketDetail;
import com.gym.crm.application.view.LeadDetail;
import com.gym.member.api.MemberDirectory;
import com.gym.member.api.MemberRef;
import com.gym.shared.error.DomainException;
import com.gym.staff.api.StaffDirectory;
import com.gym.staff.api.StaffRef;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
class CrmViewAssembler {
    private final BranchDirectory branchDirectory;
    private final StaffDirectory staffDirectory;
    private final MemberDirectory memberDirectory;

    CrmViewAssembler(
            BranchDirectory branchDirectory,
            StaffDirectory staffDirectory,
            MemberDirectory memberDirectory
    ) {
        this.branchDirectory = branchDirectory;
        this.staffDirectory = staffDirectory;
        this.memberDirectory = memberDirectory;
    }

    List<LeadDetail> leads(Collection<ReadCrmPort.LeadSource> sources) {
        Map<Long, BranchRef> branches = branches(sources.stream()
                .map(ReadCrmPort.LeadSource::branchId).collect(Collectors.toSet()));
        Map<Long, StaffRef> staff = staff(sources.stream()
                .map(ReadCrmPort.LeadSource::assignedTo)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, MemberRef> members = members(sources.stream()
                .map(ReadCrmPort.LeadSource::convertedMemberId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet()));
        return sources.stream().map(source -> {
            BranchRef branch = require(branches, source.branchId(), "branch");
            StaffRef assignee = optional(staff, source.assignedTo());
            MemberRef member = optional(members, source.convertedMemberId());
            return new LeadDetail(
                    source.code(), branch.code(), branch.name(), source.fullName(),
                    source.phone(), source.email(), source.source(), source.interestedService(),
                    source.status(), code(assignee), name(assignee), source.nextFollowUpAt(),
                    member == null ? null : member.code(), source.createdAt(), source.updatedAt()
            );
        }).toList();
    }

    List<CareTaskDetail> tasks(Collection<ReadCrmPort.CareTaskSource> sources) {
        Map<Long, BranchRef> branches = branches(sources.stream()
                .map(ReadCrmPort.CareTaskSource::branchId).collect(Collectors.toSet()));
        Map<Long, StaffRef> staff = staff(sources.stream()
                .map(ReadCrmPort.CareTaskSource::assignedTo)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet()));
        Map<Long, MemberRef> members = members(sources.stream()
                .map(ReadCrmPort.CareTaskSource::memberId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet()));
        return sources.stream().map(source -> {
            StaffRef assignee = optional(staff, source.assignedTo());
            MemberRef member = optional(members, source.memberId());
            return new CareTaskDetail(
                    source.taskCode(), require(branches, source.branchId(), "branch").code(),
                    member == null ? null : member.code(), member == null ? null : member.fullName(),
                    source.leadCode(), source.taskType(), code(assignee), name(assignee),
                    source.relatedBookingCode(), source.dueAt(), source.status(),
                    source.result(), source.note(),
                    source.createdAt(), source.updatedAt()
            );
        }).toList();
    }

    List<CareNoteDetail> notes(Collection<ReadCrmPort.CareNoteSource> sources) {
        Map<Long, BranchRef> branches = branches(sources.stream()
                .map(ReadCrmPort.CareNoteSource::branchId).collect(Collectors.toSet()));
        Map<Long, StaffRef> staff = staff(sources.stream()
                .map(ReadCrmPort.CareNoteSource::authorStaffId).collect(Collectors.toSet()));
        Map<Long, MemberRef> members = members(sources.stream()
                .map(ReadCrmPort.CareNoteSource::memberId).collect(Collectors.toSet()));
        return sources.stream().map(source -> {
            StaffRef author = require(staff, source.authorStaffId(), "staff");
            MemberRef member = require(members, source.memberId(), "member");
            return new CareNoteDetail(
                    source.noteCode(), require(branches, source.branchId(), "branch").code(),
                    member.code(), member.fullName(), author.employeeCode(), author.fullName(),
                    source.noteType(), source.note(), source.createdAt()
            );
        }).toList();
    }

    List<CrmTicketDetail> tickets(Collection<ReadCrmPort.TicketSource> sources) {
        Map<Long, BranchRef> branches = branches(sources.stream()
                .map(ReadCrmPort.TicketSource::branchId).collect(Collectors.toSet()));
        Set<Long> staffIds = sources.stream().map(ReadCrmPort.TicketSource::assignedTo)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, StaffRef> staff = staff(staffIds);
        Map<Long, MemberRef> members = members(sources.stream()
                .map(ReadCrmPort.TicketSource::memberId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet()));
        return sources.stream().map(source -> {
            BranchRef branch = require(branches, source.branchId(), "branch");
            StaffRef assignee = optional(staff, source.assignedTo());
            MemberRef member = optional(members, source.memberId());
            return new CrmTicketDetail(
                    source.ticketCode(), branch.code(), branch.name(),
                    member == null ? null : member.code(), member == null ? null : member.fullName(),
                    source.category(), source.priority(), source.status(), code(assignee), name(assignee),
                    source.description(), source.resolution(), source.createdAt(), source.updatedAt()
            );
        }).toList();
    }

    private Map<Long, BranchRef> branches(Collection<Long> ids) {
        return branchDirectory.findRefsByIds(ids).stream()
                .collect(Collectors.toMap(BranchRef::id, Function.identity()));
    }

    private Map<Long, StaffRef> staff(Collection<Long> ids) {
        return staffDirectory.findRefsByIds(ids).stream()
                .collect(Collectors.toMap(StaffRef::id, Function.identity()));
    }

    private Map<Long, MemberRef> members(Collection<Long> ids) {
        return memberDirectory.findRefsByIds(ids).stream()
                .collect(Collectors.toMap(MemberRef::id, Function.identity()));
    }

    private static String code(StaffRef ref) {
        return ref == null ? null : ref.employeeCode();
    }

    private static String name(StaffRef ref) {
        return ref == null ? null : ref.fullName();
    }

    private static <T> T optional(Map<Long, T> values, Long id) {
        return id == null ? null : require(values, id, "reference");
    }

    private static <T> T require(Map<Long, T> values, long id, String type) {
        T value = values.get(id);
        if (value == null) {
            throw DomainException.conflict("CRM " + type + " reference no longer exists: " + id);
        }
        return value;
    }
}
