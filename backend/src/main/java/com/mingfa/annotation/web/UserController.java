package com.mingfa.annotation.web;

import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {
    private final UserService service;
    @GetMapping public List<ApiDtos.UserView> list() { return service.list(); }
    @GetMapping("/annotators") public List<ApiDtos.UserView> annotators() { return service.annotators(); }
    @PostMapping public ApiDtos.UserView create(@Valid @RequestBody ApiDtos.UserRequest request,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.create(request, actor, http); }
    @PutMapping("/{id}") public ApiDtos.UserView update(@PathVariable String id, @Valid @RequestBody ApiDtos.UserUpdateRequest request,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.update(id, request, actor, http); }
    @PostMapping("/{id}/reset-password") public void reset(@PathVariable String id, @Valid @RequestBody ApiDtos.ResetPasswordRequest request,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { service.resetPassword(id, request, actor, http); }
}
