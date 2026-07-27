package com.mingfa.annotation.web;

import com.mingfa.annotation.domain.SchemaVersion;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.service.SchemaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/schemas")
@RequiredArgsConstructor
public class SchemaController {
    private final SchemaService service;
    @GetMapping public List<SchemaVersion> list() { return service.list(); }
    @PostMapping @PreAuthorize("hasRole('ADMIN')") public SchemaVersion create(@Valid @RequestBody ApiDtos.SchemaRequest request,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.create(request, actor, http); }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public void delete(@PathVariable String id,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { service.delete(id, actor, http); }
}
