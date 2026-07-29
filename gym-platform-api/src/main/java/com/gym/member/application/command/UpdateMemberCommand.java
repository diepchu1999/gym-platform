package com.gym.member.application.command;

import com.gym.member.domain.Gender;
import com.gym.shared.error.DomainException;
import com.gym.shared.validation.Enums;
import com.gym.shared.validation.Validations;

import java.time.LocalDate;

public record UpdateMemberCommand(
        String fullName,
        String phone,
        String email,
        boolean emailProvided,
        Gender gender,
        boolean genderProvided,
        LocalDate dateOfBirth,
        boolean dateOfBirthProvided,
        String homeBranchCode
) {
    public static UpdateMemberCommand from(
            String fullName,
            String phone,
            String email,
            String gender,
            String dateOfBirth,
            String homeBranchCode
    ) {
        if (fullName == null
                && phone == null
                && email == null
                && gender == null
                && dateOfBirth == null
                && homeBranchCode == null) {
            throw DomainException.validation("At least one member profile field is required");
        }

        return new UpdateMemberCommand(
                fullName == null ? null : Validations.requireText(fullName, "fullName"),
                phone == null ? null : Validations.requirePhone(phone),
                Validations.trimToNull(email),
                email != null,
                Enums.parseStrict(Gender.class, "gender", gender),
                gender != null,
                Validations.optionalDate(dateOfBirth, "dateOfBirth"),
                dateOfBirth != null,
                homeBranchCode == null ? null : Validations.requireText(homeBranchCode, "homeBranchCode")
        );
    }
}
