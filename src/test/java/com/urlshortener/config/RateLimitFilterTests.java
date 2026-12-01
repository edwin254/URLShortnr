package com.urlshortener.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTests {

    @Test
    void returnsTooManyRequestsAfterTheWindowLimit() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(2);

        assertThat(createLink(filter).getStatus()).isEqualTo(200);
        assertThat(createLink(filter).getStatus()).isEqualTo(200);

        MockHttpServletResponse blocked = createLink(filter);
        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(blocked.getHeader("Retry-After")).isNotNull();
        assertThat(blocked.getContentAsString()).contains("\"status\":429");
    }

    @Test
    void doesNotLimitOtherEndpoints() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(1);

        for (int index = 0; index < 3; index++) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/urls/abc");
            request.setServletPath("/api/urls/abc");
            request.setRemoteAddr("192.0.2.1");
            request.addHeader("Content-Type", "application/json");

            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());

            assertThat(response.getStatus()).isEqualTo(200);
        }
    }

    private MockHttpServletResponse createLink(RateLimitFilter filter) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/urls");
        request.setServletPath("/api/urls");
        request.setRemoteAddr("192.0.2.10");
        request.addHeader("Content-Type", "application/json");

        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
