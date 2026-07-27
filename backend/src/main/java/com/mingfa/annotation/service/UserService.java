package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.DomainEnums;
import com.mingfa.annotation.domain.UserAccount;
import com.mingfa.annotation.repository.UserAccountRepository;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.web.ApiDtos;
import com.mingfa.annotation.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserAccountRepository repository;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public List<ApiDtos.UserView> list() {
        return repository.findAll().stream().filter(user -> !user.isDeleted())
                .sorted(Comparator.comparing(UserAccount::getUsername)).map(ApiDtos.UserView::from).toList();
    }

    public List<ApiDtos.UserView> annotators() {
        return list().stream().filter(user -> user.role() == DomainEnums.Role.ANNOTATOR && user.enabled()).toList();
    }

    public ApiDtos.UserView create(ApiDtos.UserRequest request, AuthPrincipal actor, HttpServletRequest http) {
        String username = request.username().trim().toLowerCase();
        if (repository.existsByUsernameAndDeletedFalse(username)) throw ApiException.conflict("用户名已存在");
        UserAccount saved = repository.save(UserAccount.builder().username(username).displayName(request.displayName().trim())
                .role(request.role()).passwordHash(encoder.encode(request.password())).enabled(true)
                .mustChangePassword(true).build());
        audit.record(actor, "USER_CREATED", "USER", saved.getId(), "创建用户 " + username, http);
        return ApiDtos.UserView.from(saved);
    }

    public ApiDtos.UserView update(String id, ApiDtos.UserUpdateRequest request, AuthPrincipal actor, HttpServletRequest http) {
        UserAccount user = getEntity(id);
        user.setDisplayName(request.displayName().trim());
        user.setRole(request.role());
        user.setEnabled(request.enabled());
        UserAccount saved = repository.save(user);
        audit.record(actor, "USER_UPDATED", "USER", id, "更新用户资料与状态", http);
        return ApiDtos.UserView.from(saved);
    }

    public void resetPassword(String id, ApiDtos.ResetPasswordRequest request, AuthPrincipal actor, HttpServletRequest http) {
        UserAccount user = getEntity(id);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setMustChangePassword(true);
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        repository.save(user);
        audit.record(actor, "PASSWORD_RESET", "USER", id, "管理员重置密码", http);
    }

    public UserAccount getEntity(String id) {
        UserAccount user = repository.findById(id).orElseThrow(() -> ApiException.notFound("用户不存在"));
        if (user.isDeleted()) throw ApiException.notFound("用户不存在");
        return user;
    }
}
