package com.mingfa.annotation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mingfa.annotation.domain.AnnotationRecord;
import com.mingfa.annotation.domain.AnnotationTask;
import com.mingfa.annotation.security.AuthPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ExportService {
    private final TaskService tasks;
    private final ObjectMapper mapper;

    public byte[] taskJson(String taskId, AuthPrincipal principal) {
        try {
            AnnotationTask task = tasks.get(taskId, principal);
            List<AnnotationRecord> records = tasks.records(taskId, principal);
            Map<String, Object> manifest = new LinkedHashMap<>();
            manifest.put("exportedAt", Instant.now()); manifest.put("task", task); manifest.put("annotations", records);
            return mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(manifest);
        } catch (Exception ex) {
            throw new IllegalStateException("导出失败", ex);
        }
    }

    public byte[] taskCsv(String taskId, AuthPrincipal principal) {
        StringBuilder csv = new StringBuilder("taskId,scope,targetId,field,value\r\n");
        for (AnnotationRecord record : tasks.records(taskId, principal)) {
            record.getValues().forEach((key, value) -> csv.append(escape(taskId)).append(',').append(record.getScope()).append(',')
                    .append(escape(record.getTargetId())).append(',').append(escape(key)).append(',').append(escape(String.valueOf(value))).append("\r\n"));
        }
        return ("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8);
    }

    private String escape(String value) {
        String safe = value == null ? "" : value;
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
