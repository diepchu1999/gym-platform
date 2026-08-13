package com.gym.security.application.port.in;

import com.gym.security.application.view.StaffAccessProfile;

public interface GetCurrentStaffAccessUseCase {
    StaffAccessProfile handle(String keycloakUserId);
}
