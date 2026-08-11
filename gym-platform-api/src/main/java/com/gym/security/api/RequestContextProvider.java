package com.gym.security.api;

import java.util.Optional;

public interface RequestContextProvider {
    Optional<String> currentIpAddress();
}
