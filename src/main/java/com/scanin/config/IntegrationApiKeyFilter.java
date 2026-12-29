package com.scanin.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

@Component
public class IntegrationApiKeyFilter extends OncePerRequestFilter {

    private final String configuredKey;

    public IntegrationApiKeyFilter(@Value("${integration.one-c.api-key:}") String configuredKey) {
        this.configuredKey = configuredKey;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/api/1c/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String suppliedKey = request.getHeader("X-1C-API-Key");
        if (configuredKey.isBlank() || configuredKey.getBytes(StandardCharsets.UTF_8).length < 32 || suppliedKey == null ||
                !MessageDigest.isEqual(configuredKey.getBytes(StandardCharsets.UTF_8),
                        suppliedKey.getBytes(StandardCharsets.UTF_8))) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "1C inteqrasiya açarı yanlışdır və ya təyin edilməyib.");
            return;
        }

        var authentication = new UsernamePasswordAuthenticationToken(
                "one-c-integration", null, List.of(new SimpleGrantedAuthority("ROLE_INTEGRATION")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }
}
