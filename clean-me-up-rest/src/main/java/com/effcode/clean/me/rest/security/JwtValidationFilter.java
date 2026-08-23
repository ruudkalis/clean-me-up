package com.effcode.clean.me.rest.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** JWT integration scaffold; the API remains public until issuer rules are configured. */
@Component
public class JwtValidationFilter extends OncePerRequestFilter {
    public static final String JWT_SUBJECT_ATTRIBUTE = "jwt.subject";
    public static final String JWT_VALIDATED_ATTRIBUTE = "jwt.validated";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String bearerToken = bearerToken(request);
        if (bearerToken != null) {
            // TODO: Verify signature and expiry against the configured issuer/JWK set.
            // TODO: Extract the real subject and apply endpoint authorization rules.
            request.setAttribute(JWT_SUBJECT_ATTRIBUTE, "unverified-jwt-subject");
            request.setAttribute(JWT_VALIDATED_ATTRIBUTE, false);
        }
        filterChain.doFilter(request, response);
    }

    private static String bearerToken(HttpServletRequest request) {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }

        String token = authorization.substring("Bearer ".length()).trim();
        return token.isEmpty() ? null : token;
    }
}
