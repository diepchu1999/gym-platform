DELETE FROM massage.massage_staff_availability
WHERE staff_id = :staffId
  AND branch_id = :branchId
