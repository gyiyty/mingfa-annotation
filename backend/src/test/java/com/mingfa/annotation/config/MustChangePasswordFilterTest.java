package com.mingfa.annotation.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mingfa.annotation.domain.DomainEnums;
import com.mingfa.annotation.security.AuthPrincipal;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class MustChangePasswordFilterTest {
    private final MustChangePasswordFilter filter = new MustChangePasswordFilter(new ObjectMapper());

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void blocksBusinessApisUntilInitialPasswordIsChanged() throws Exception {
        authenticate(true);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/tasks");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> continued.set(true));

        assertEquals(428, response.getStatus());
        assertFalse(continued.get());
        assertTrue(response.getContentAsString().contains("PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    void permitsPasswordAndSessionEndpoints() throws Exception {
        authenticate(true);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/change-password");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean continued = new AtomicBoolean();

        filter.doFilter(request, response, (req, res) -> continued.set(true));

        assertTrue(continued.get());
    }

    @Test
    void permitsUsersWhosePasswordHasAlreadyChanged() throws Exception {
        authenticate(false);
        AtomicBoolean continued = new AtomicBoolean();
        filter.doFilter(new MockHttpServletRequest("GET", "/api/v1/tasks"), new MockHttpServletResponse(),
                (req, res) -> continued.set(true));
        assertTrue(continued.get());
    }

    private void authenticate(boolean mustChangePassword) {
        AuthPrincipal principal = new AuthPrincipal("u1", "admin", "管理员", DomainEnums.Role.ADMIN, mustChangePassword);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }
}
