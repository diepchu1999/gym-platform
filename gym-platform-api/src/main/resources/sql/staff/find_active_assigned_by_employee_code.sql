SELECT DISTINCT
    staff.id,
    staff.employee_code,
    staff.full_name
FROM staff.staff_staff staff
JOIN staff.staff_branch_assignment assignment
  ON assignment.staff_id = staff.id
WHERE staff.employee_code = :employeeCode
  AND staff.status = 'ACTIVE'
  AND assignment.branch_id = :branchId
  AND assignment.role_id = :roleId
  AND assignment.active = true
