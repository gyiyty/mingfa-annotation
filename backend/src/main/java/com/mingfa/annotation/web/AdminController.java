package com.mingfa.annotation.web;

import com.mingfa.annotation.domain.AuditEvent;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.service.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.time.Duration;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AdminController {
    private final AuditService audit;
    private final DashboardService dashboard;
    private final ExportService exports;
    private final RateLimitService rateLimits;

    @GetMapping("/dashboard") public Map<String, Long> dashboard() { return dashboard.statistics(); }

    @GetMapping("/audit-events") @PreAuthorize("hasRole('ADMIN')")
    public ApiDtos.PageResponse<AuditEvent> audit(@RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="50") int size) {
        return ApiDtos.PageResponse.from(audit.list(page, size));
    }

    @GetMapping("/exports/tasks/{taskId}") @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> export(@PathVariable String taskId, @RequestParam(defaultValue="json") String format,
                                         @AuthenticationPrincipal AuthPrincipal principal, HttpServletRequest request) {
        rateLimits.check("export:" + principal.id(), 5, Duration.ofMinutes(1), "导出请求过于频繁，请稍后再试");
        boolean csv = format.equalsIgnoreCase("csv");
        byte[] body = csv ? exports.taskCsv(taskId, principal) : exports.taskJson(taskId, principal);
        audit.record(principal, "TASK_EXPORTED", "TASK", taskId, "format=" + (csv ? "csv" : "json"), request);
        return ResponseEntity.ok().contentType(csv ? MediaType.parseMediaType("text/csv;charset=UTF-8") : MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=task-" + taskId + "." + (csv ? "csv" : "json"))
                .body(body);
    }
}
