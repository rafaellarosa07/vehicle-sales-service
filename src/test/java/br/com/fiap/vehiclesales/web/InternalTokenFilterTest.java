package br.com.fiap.vehiclesales.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class InternalTokenFilterTest {

    @Test
    void shouldSkipWhenTokenIsNotConfigured() throws Exception {
        InternalTokenFilter filter = new InternalTokenFilter("");
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/internal/vehicles/1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    void shouldNotProtectPublicRoutes() throws Exception {
        InternalTokenFilter filter = new InternalTokenFilter("secret");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/vehicles/available");
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void shouldAllowInternalRouteWithValidToken() throws Exception {
        InternalTokenFilter filter = new InternalTokenFilter("secret");
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/internal/vehicles/1");
        request.addHeader(InternalTokenFilter.HEADER, "secret");
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
    }
}
