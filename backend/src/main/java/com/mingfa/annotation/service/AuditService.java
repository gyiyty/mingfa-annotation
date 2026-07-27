package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.AuditEvent;
import com.mingfa.annotation.repository.AuditEventRepository;
import com.mingfa.annotation.security.AuthPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditEventRepository repository;

    public void record(AuthPrincipal actor, String action, String targetType, String targetId, String detail,
                       HttpServletRequest request) {
        repository.save(AuditEvent.builder()
                .actorId(actor == null ? null : actor.id())
                .actorName(actor == null ? "SYSTEM" : actor.username())
                .action(action).targetType(targetType).targetId(targetId)
                .detail(sanitize(detail)).ipAddress(clientIp(request)).build());
    }

    public Page<AuditEvent> list(int page, int size) {
        return repository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, Math.min(size, 100)));
    }

    private String sanitize(String value) {
        if (value == null) return null;
        return value.replaceAll("(?i)(password|token|secret)=[^,; ]+", "$1=***");
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) return null;
        String forwarded = request.getHeader("X-Forwarded-For");
        return forwarded == null ? request.getRemoteAddr() : forwarded.split(",")[0].trim();
    }
}
