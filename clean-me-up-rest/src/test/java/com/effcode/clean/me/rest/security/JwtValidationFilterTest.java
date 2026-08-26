package com.effcode.clean.me.rest.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class JwtValidationFilterTest {

    @Test
    void passesTheRequestThroughWhileJwtValidationIsNotImplemented() throws Exception {
        var request = new MockHttpServletRequest();
        var response = new MockHttpServletResponse();
        var filterChain = new MockFilterChain();

        new JwtValidationFilter().doFilter(request, response, filterChain);

        assertThat(filterChain.getRequest()).isSameAs(request);
        assertThat(filterChain.getResponse()).isSameAs(response);
    }

    @Test
    void recordsAnUnverifiedJwtContextForBearerTokens() throws Exception {
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer example-token");

        new JwtValidationFilter().doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(request.getAttribute(JwtValidationFilter.JWT_SUBJECT_ATTRIBUTE))
                .isEqualTo("unverified-jwt-subject");
        assertThat(request.getAttribute(JwtValidationFilter.JWT_VALIDATED_ATTRIBUTE)).isEqualTo(false);
    }
}
