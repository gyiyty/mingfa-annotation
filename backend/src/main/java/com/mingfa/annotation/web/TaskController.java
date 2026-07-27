package com.mingfa.annotation.web;

import com.mingfa.annotation.domain.*;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.service.TaskService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tasks")
@RequiredArgsConstructor
public class TaskController {
    private final TaskService service;
    @GetMapping public ApiDtos.PageResponse<AnnotationTask> list(@AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required=false) DomainEnums.TaskStatus status, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) { return ApiDtos.PageResponse.from(service.list(principal, status, page, size)); }
    @GetMapping("/{id}") public AnnotationTask get(@PathVariable String id, @AuthenticationPrincipal AuthPrincipal principal) { return service.get(id, principal); }
    @PostMapping @PreAuthorize("hasRole('ADMIN')") public AnnotationTask create(@Valid @RequestBody ApiDtos.TaskCreateRequest request,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.create(request, actor, http); }
    @GetMapping("/{id}/annotations") public List<AnnotationRecord> annotations(@PathVariable String id,
            @AuthenticationPrincipal AuthPrincipal principal) { return service.records(id, principal); }
    @PutMapping("/{id}/annotations") public AnnotationRecord save(@PathVariable String id,
            @Valid @RequestBody ApiDtos.AnnotationSaveRequest request, @AuthenticationPrincipal AuthPrincipal actor,
            HttpServletRequest http) { return service.save(id, request, actor, http); }
    @PostMapping("/{id}/submit") public AnnotationTask submit(@PathVariable String id,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.submit(id, actor, http); }
    @GetMapping("/{id}/reviews") public List<ReviewRecord> reviews(@PathVariable String id,
            @AuthenticationPrincipal AuthPrincipal principal) { return service.reviews(id, principal); }
    @PostMapping("/{id}/review") @PreAuthorize("hasRole('ADMIN')") public AnnotationTask review(@PathVariable String id,
            @Valid @RequestBody ApiDtos.ReviewRequest request, @AuthenticationPrincipal AuthPrincipal actor,
            HttpServletRequest http) { return service.review(id, request, actor, http); }
    @PostMapping("/{id}/cancel") @PreAuthorize("hasRole('ADMIN')") public AnnotationTask cancel(@PathVariable String id,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.cancel(id, actor, http); }
}
