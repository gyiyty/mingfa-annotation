package com.mingfa.annotation.web;

import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.security.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;
    private final com.mingfa.annotation.service.RateLimitService rateLimits;

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) { return Map.of("token", token.getToken(), "headerName", token.getHeaderName()); }

    @PostMapping("/login")
    public AuthPrincipal login(@Valid @RequestBody ApiDtos.LoginRequest request, HttpServletRequest http, HttpServletResponse response) {
        rateLimits.check("login:" + http.getRemoteAddr(), 10, Duration.ofMinutes(1), "登录请求过于频繁，请稍后再试");
        return service.login(request.username(), request.password(), http, response);
    }

    @PostMapping("/logout")
    public void logout(@AuthenticationPrincipal AuthPrincipal principal, HttpServletRequest request, HttpServletResponse response) {
        service.logout(principal, request, response);
    }

    @GetMapping("/me")
    public AuthPrincipal me(@AuthenticationPrincipal AuthPrincipal principal) { return principal; }

    @PostMapping("/change-password")
    public AuthPrincipal changePassword(@AuthenticationPrincipal AuthPrincipal principal,
                                        @Valid @RequestBody ApiDtos.ChangePasswordRequest request,
                                        HttpServletRequest http, HttpServletResponse response) {
        return service.changePassword(principal, request.oldPassword(), request.newPassword(), http, response);
    }
}
