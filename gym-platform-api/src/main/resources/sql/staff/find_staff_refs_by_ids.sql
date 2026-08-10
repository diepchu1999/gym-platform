SELECT
    id,
    employee_code,
    full_name
FROM staff.staff_staff
WHERE id IN (:ids)
