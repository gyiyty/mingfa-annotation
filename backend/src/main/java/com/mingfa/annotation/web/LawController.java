package com.mingfa.annotation.web;

import com.mingfa.annotation.domain.LawArticle;
import com.mingfa.annotation.domain.LawDocument;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.service.LawService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/laws")
@RequiredArgsConstructor
public class LawController {
    private final LawService service;
    @GetMapping public ApiDtos.PageResponse<LawDocument> list(@RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        return ApiDtos.PageResponse.from(service.list(page, size));
    }
    @GetMapping("/{id}") public LawDocument get(@PathVariable String id) { return service.get(id); }
    @GetMapping("/{id}/articles") public List<LawArticle> articles(@PathVariable String id) { return service.articles(id); }
    @PostMapping @PreAuthorize("hasRole('ADMIN')") public LawDocument create(@Valid @RequestBody ApiDtos.LawRequest request,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.create(request, actor, http); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public LawDocument update(@PathVariable String id,
            @Valid @RequestBody ApiDtos.LawRequest request, @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) {
        return service.update(id, request, actor, http);
    }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public void delete(@PathVariable String id,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { service.delete(id, actor, http); }
    @PostMapping("/{id}/articles") @PreAuthorize("hasRole('ADMIN')") public LawArticle addArticle(@PathVariable String id,
            @Valid @RequestBody ApiDtos.ArticleRequest request, @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) {
        return service.addArticle(id, request, actor, http);
    }
    @PutMapping("/articles/{articleId}") @PreAuthorize("hasRole('ADMIN')") public LawArticle updateArticle(@PathVariable String articleId,
            @Valid @RequestBody ApiDtos.ArticleRequest request, @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) {
        return service.updateArticle(articleId, request, actor, http);
    }
    @DeleteMapping("/articles/{articleId}") @PreAuthorize("hasRole('ADMIN')") public void deleteArticle(@PathVariable String articleId,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { service.deleteArticle(articleId, actor, http); }
    @PostMapping("/import/preview") @PreAuthorize("hasRole('ADMIN')") public ApiDtos.ImportPreview preview(@RequestPart MultipartFile file) { return service.preview(file); }
    @PostMapping("/import") @PreAuthorize("hasRole('ADMIN')") public LawDocument importFile(@RequestPart MultipartFile file,
            @AuthenticationPrincipal AuthPrincipal actor, HttpServletRequest http) { return service.importFile(file, actor, http); }
}
