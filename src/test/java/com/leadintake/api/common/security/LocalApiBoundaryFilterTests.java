package com.leadintake.api.common.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalApiBoundaryFilterTests {

    @Test
    void explicitGatewayHostIsExactAndDoesNotImplyAuthentication() throws Exception {
        LocalApiBoundaryFilter filter = new LocalApiBoundaryFilter("localhost, gateway.example.test");
        MockHttpServletRequest allowed = new MockHttpServletRequest("GET", "/api/leads");
        allowed.addHeader("Host", "GATEWAY.EXAMPLE.TEST:8443");
        MockHttpServletResponse allowedResponse = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(allowed, allowedResponse, chain);
        assertThat(chain.getRequest()).isSameAs(allowed);
        assertThat(allowedResponse.getHeader("Cache-Control")).isEqualTo("no-store");

        MockHttpServletRequest denied = new MockHttpServletRequest("GET", "/api/leads");
        denied.addHeader("Host", "gateway.example.test.untrusted.example");
        denied.addHeader("X-Forwarded-Host", "gateway.example.test");
        MockHttpServletResponse deniedResponse = new MockHttpServletResponse();
        MockFilterChain deniedChain = new MockFilterChain();
        filter.doFilter(denied, deniedResponse, deniedChain);
        assertThat(deniedResponse.getStatus()).isEqualTo(403);
        assertThat(deniedChain.getRequest()).isNull();
    }

    @Test
    void rejectsAmbiguousAllowlistAtStartup() {
        for (String invalid : new String[]{"", "*", "https://localhost", "localhost:8080",
                "localhost,", "localhost@foreign.example"}) {
            assertThatThrownBy(() -> new LocalApiBoundaryFilter(invalid))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }
}
