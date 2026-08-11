package com.gym.security.adapter.in.web;

import com.gym.security.api.RequestContextProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class RequestContextState implements RequestContextProvider {
    private final ThreadLocal<String> clientIpAddress = new ThreadLocal<>();

    void setClientIpAddress(String value) {
        if (value == null || value.isBlank()) {
            clientIpAddress.remove();
            return;
        }
        clientIpAddress.set(value.trim());
    }

    void clear() {
        clientIpAddress.remove();
    }

    @Override
    public Optional<String> currentIpAddress() {
        return Optional.ofNullable(clientIpAddress.get());
    }
}
