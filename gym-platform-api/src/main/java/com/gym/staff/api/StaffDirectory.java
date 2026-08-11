package com.gym.staff.api;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface StaffDirectory {
    boolean existsById(long id);

    Optional<StaffRef> findRefById(long id);

    List<StaffRef> findRefsByIds(Collection<Long> ids);

    Optional<StaffRef> findActiveAssignedByEmployeeCode(
            String employeeCode,
            long branchId,
            long roleId
    );

    Optional<StaffRef> findActiveAssignedByEmployeeCode(
            String employeeCode,
            long branchId
    );
}
