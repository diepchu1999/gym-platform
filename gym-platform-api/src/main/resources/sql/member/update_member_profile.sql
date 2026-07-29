UPDATE member.member_profile
SET full_name = COALESCE(:fullName, full_name),
    phone = COALESCE(:phone, phone),
    email = CASE WHEN :emailProvided THEN :email ELSE email END,
    gender = CASE WHEN :genderProvided THEN :gender ELSE gender END,
    date_of_birth = CASE WHEN :dateOfBirthProvided THEN :dateOfBirth ELSE date_of_birth END,
    home_branch_id = COALESCE(:homeBranchId, home_branch_id)
WHERE code = :code
