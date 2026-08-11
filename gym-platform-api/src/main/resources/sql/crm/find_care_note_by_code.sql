SELECT id,
       note_code,
       branch_id,
       member_id,
       author_staff_id,
       note_type,
       note,
       created_at
FROM crm.crm_care_note
WHERE note_code = :code
