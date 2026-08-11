package com.gym.security.adapter.in.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
class RequestContextCaptureFilter extends OncePerRequestFilter {
    private final RequestContextState contextState;

    RequestContextCaptureFilter(RequestContextState contextState) {
        this.contextState = contextState;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            contextState.setClientIpAddress(normalize(request.getRemoteAddr()));
            filterChain.doFilter(request, response);
        } finally {
            contextState.clear();
        }
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim();
        return normalized.length() <= 45 ? normalized : normalized.substring(0, 45);
    }
}
