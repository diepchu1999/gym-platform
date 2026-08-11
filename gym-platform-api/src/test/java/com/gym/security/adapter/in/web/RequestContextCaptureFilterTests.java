package com.gym.security.adapter.in.web;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestContextCaptureFilterTests {
    @Test
    void capturesRemoteAddressForTheRequestAndAlwaysClearsIt() throws Exception {
        RequestContextState state = new RequestContextState();
        RequestContextCaptureFilter filter = new RequestContextCaptureFilter(state);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.7");

        filter.doFilter(
                request,
                new MockHttpServletResponse(),
                (req, res) -> assertEquals(
                        "203.0.113.7",
                        state.currentIpAddress().orElseThrow()
                )
        );

        assertTrue(state.currentIpAddress().isEmpty());
    }
}
