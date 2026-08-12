package com.gym.member.application.port.out;

import com.gym.member.application.command.CreateMemberCommand;
import com.gym.member.domain.Gender;
import com.gym.member.domain.MemberStatus;

import java.time.LocalDate;

public interface WriteMemberPort {
    long insert(CreateMemberCommand command, long homeBranchId);

    int updateProfile(String code, MemberProfileUpdate update);

    int updateStatusByCode(String code, MemberStatus expectedStatus, MemberStatus targetStatus);

    int updateStatusById(long id, MemberStatus expectedStatus, MemberStatus targetStatus);

    int restoreStatusByCode(String code);

    int markStudentVerified(long id);

    int linkUserAccount(long memberId, long userAccountId);

    record MemberProfileUpdate(
            String fullName,
            String phone,
            String email,
            boolean emailProvided,
            Gender gender,
            boolean genderProvided,
            LocalDate dateOfBirth,
            boolean dateOfBirthProvided,
            Long homeBranchId
    ) {
    }
}
