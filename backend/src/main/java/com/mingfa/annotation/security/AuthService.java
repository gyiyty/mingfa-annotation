package com.mingfa.annotation.security;

import com.mingfa.annotation.domain.UserAccount;
import com.mingfa.annotation.repository.UserAccountRepository;
import com.mingfa.annotation.service.AuditService;
import com.mingfa.annotation.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final int MAX_FAILURES = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final HttpSessionSecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    public AuthPrincipal login(String username, String password, HttpServletRequest request, HttpServletResponse response) {
        UserAccount user = users.findByUsernameAndDeletedFalse(username.trim().toLowerCase())
                .orElseThrow(() -> invalidCredentials(null, request));
        if (!user.isEnabled()) throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_DISABLED", "账号已停用");
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.LOCKED, "ACCOUNT_LOCKED", "登录失败次数过多，请稍后再试");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) throw invalidCredentials(user, request);

        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        users.save(user);
        AuthPrincipal principal = principal(user);
        saveAuthentication(principal, request, response);
        auditService.record(principal, "AUTH_LOGIN", "USER", user.getId(), "登录成功", request);
        return principal;
    }

    public void logout(AuthPrincipal principal, HttpServletRequest request, HttpServletResponse response) {
        auditService.record(principal, "AUTH_LOGOUT", "USER", principal.id(), "退出登录", request);
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        contextRepository.saveContext(SecurityContextHolder.createEmptyContext(), request, response);
        SecurityContextHolder.clearContext();
    }

    public AuthPrincipal changePassword(AuthPrincipal principal, String oldPassword, String newPassword,
                                        HttpServletRequest request, HttpServletResponse response) {
        UserAccount user = users.findById(principal.id()).orElseThrow(() -> ApiException.notFound("用户不存在"));
        if (!passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw ApiException.badRequest("原密码不正确");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        users.save(user);
        auditService.record(principal, "PASSWORD_CHANGED", "USER", user.getId(), "用户修改密码", request);
        AuthPrincipal updated = principal(user);
        saveAuthentication(updated, request, response);
        return updated;
    }

    public static AuthPrincipal principal(UserAccount user) {
        return new AuthPrincipal(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole(), user.isMustChangePassword());
    }

    private ApiException invalidCredentials(UserAccount user, HttpServletRequest request) {
        if (user != null) {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= MAX_FAILURES) user.setLockedUntil(Instant.now().plus(LOCK_DURATION));
            users.save(user);
            auditService.record(principal(user), "AUTH_FAILED", "USER", user.getId(), "登录失败", request);
        }
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "用户名或密码错误");
    }

    private void saveAuthentication(AuthPrincipal principal, HttpServletRequest request, HttpServletResponse response) {
        UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
    }
}
