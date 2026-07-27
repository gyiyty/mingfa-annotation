package com.mingfa.annotation.security;

import com.mingfa.annotation.domain.DomainEnums;
import com.mingfa.annotation.domain.UserAccount;
import com.mingfa.annotation.repository.UserAccountRepository;
import com.mingfa.annotation.service.AuditService;
import com.mingfa.annotation.web.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock UserAccountRepository users;
    @Mock PasswordEncoder encoder;
    @Mock AuditService audit;
    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new AuthService(users, encoder, audit);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void successfulLoginCreatesSessionAndClearsFailures() {
        UserAccount user = user();
        user.setFailedAttempts(2);
        when(users.findByUsernameAndDeletedFalse("admin")).thenReturn(Optional.of(user));
        when(encoder.matches("Admin@12345", "hash")).thenReturn(true);
        MockHttpServletRequest request = new MockHttpServletRequest();

        AuthPrincipal principal = service.login(" ADMIN ", "Admin@12345", request, new MockHttpServletResponse());

        assertEquals("admin", principal.username());
        assertEquals(0, user.getFailedAttempts());
        assertNull(user.getLockedUntil());
        assertNotNull(request.getSession(false));
        verify(audit).record(eq(principal), eq("AUTH_LOGIN"), eq("USER"), eq("u1"), anyString(), eq(request));
    }

    @Test
    void fifthPasswordFailureLocksAccount() {
        UserAccount user = user();
        user.setFailedAttempts(4);
        when(users.findByUsernameAndDeletedFalse("admin")).thenReturn(Optional.of(user));
        when(encoder.matches(anyString(), anyString())).thenReturn(false);

        ApiException exception = assertThrows(ApiException.class,
                () -> service.login("admin", "wrong", new MockHttpServletRequest(), new MockHttpServletResponse()));

        assertEquals("INVALID_CREDENTIALS", exception.getCode());
        assertEquals(5, user.getFailedAttempts());
        assertTrue(user.getLockedUntil().isAfter(Instant.now()));
    }

    @Test
    void activeLockAndDisabledAccountAreRejected() {
        UserAccount locked = user();
        locked.setLockedUntil(Instant.now().plusSeconds(60));
        when(users.findByUsernameAndDeletedFalse("admin")).thenReturn(Optional.of(locked));
        assertEquals("ACCOUNT_LOCKED", assertThrows(ApiException.class,
                () -> service.login("admin", "x", new MockHttpServletRequest(), new MockHttpServletResponse())).getCode());

        UserAccount disabled = user();
        disabled.setEnabled(false);
        when(users.findByUsernameAndDeletedFalse("admin")).thenReturn(Optional.of(disabled));
        assertEquals("ACCOUNT_DISABLED", assertThrows(ApiException.class,
                () -> service.login("admin", "x", new MockHttpServletRequest(), new MockHttpServletResponse())).getCode());
    }

    @Test
    void passwordChangeClearsMandatoryChangeFlag() {
        UserAccount user = user();
        user.setMustChangePassword(true);
        when(users.findById("u1")).thenReturn(Optional.of(user));
        when(encoder.matches("old", "hash")).thenReturn(true);
        when(encoder.encode("Changed@123")).thenReturn("new-hash");

        AuthPrincipal changed = service.changePassword(AuthService.principal(user), "old", "Changed@123",
                new MockHttpServletRequest(), new MockHttpServletResponse());

        assertFalse(changed.mustChangePassword());
        assertEquals("new-hash", user.getPasswordHash());
    }

    @Test
    void logoutInvalidatesExistingSession() {
        UserAccount user = user();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession(true);
        service.logout(AuthService.principal(user), request, new MockHttpServletResponse());
        assertNull(request.getSession(false));
    }

    private UserAccount user() {
        return UserAccount.builder().id("u1").username("admin").displayName("管理员")
                .role(DomainEnums.Role.ADMIN).passwordHash("hash").enabled(true).build();
    }
}
