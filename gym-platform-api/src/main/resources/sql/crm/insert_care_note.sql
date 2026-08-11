INSERT INTO crm.crm_care_note (
    branch_id,
    member_id,
    author_staff_id,
    note_type,
    note
) VALUES (
    :branchId,
    :memberId,
    :authorStaffId,
    :noteType,
    :note
)
RETURNING id, note_code AS code
