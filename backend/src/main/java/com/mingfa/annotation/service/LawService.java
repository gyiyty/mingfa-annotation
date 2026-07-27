package com.mingfa.annotation.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mingfa.annotation.domain.*;
import com.mingfa.annotation.repository.*;
import com.mingfa.annotation.security.AuthPrincipal;
import com.mingfa.annotation.web.ApiDtos;
import com.mingfa.annotation.web.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class LawService {
    private static final Pattern ARTICLE = Pattern.compile("(?m)^(第[一二三四五六七八九十百千万0-9]+条)[ \\t]*(.*)$");
    private final LawDocumentRepository laws;
    private final LawArticleRepository articles;
    private final SearchService search;
    private final AuditService audit;
    private final ObjectMapper mapper;

    public Page<LawDocument> list(int page, int size) {
        return laws.findByDeletedFalse(PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
    }

    public LawDocument get(String id) { return laws.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("法律不存在")); }
    public List<LawArticle> articles(String lawId) { get(lawId); return articles.findByLawIdAndDeletedFalseOrderByOrderIndexAsc(lawId); }

    public LawDocument create(ApiDtos.LawRequest request, AuthPrincipal actor, HttpServletRequest http) {
        LawDocument saved = laws.save(apply(LawDocument.builder().createdBy(actor.username()).build(), request));
        audit.record(actor, "LAW_CREATED", "LAW", saved.getId(), saved.getTitle(), http);
        return saved;
    }

    public LawDocument update(String id, ApiDtos.LawRequest request, AuthPrincipal actor, HttpServletRequest http) {
        LawDocument saved = laws.save(apply(get(id), request));
        articles(saved.getId()).forEach(search::index);
        audit.record(actor, "LAW_UPDATED", "LAW", id, saved.getTitle(), http);
        return saved;
    }

    public void delete(String id, AuthPrincipal actor, HttpServletRequest http) {
        LawDocument law = get(id);
        law.setDeleted(true);
        laws.save(law);
        articles(id).forEach(article -> { article.setDeleted(true); articles.save(article); search.delete(article.getId()); });
        audit.record(actor, "LAW_DELETED", "LAW", id, law.getTitle(), http);
    }

    public LawArticle addArticle(String lawId, ApiDtos.ArticleRequest request, AuthPrincipal actor, HttpServletRequest http) {
        get(lawId);
        LawArticle saved = articles.save(LawArticle.builder().lawId(lawId).articleNo(request.articleNo()).heading(request.heading())
                .content(request.content()).orderIndex(request.orderIndex()).path(request.path())
                .searchStatus(DomainEnums.SearchStatus.PENDING).build());
        search.index(saved);
        audit.record(actor, "ARTICLE_CREATED", "ARTICLE", saved.getId(), request.articleNo(), http);
        return saved;
    }

    public LawArticle updateArticle(String id, ApiDtos.ArticleRequest request, AuthPrincipal actor, HttpServletRequest http) {
        LawArticle article = articles.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("条文不存在"));
        article.setArticleNo(request.articleNo()); article.setHeading(request.heading()); article.setContent(request.content());
        article.setOrderIndex(request.orderIndex()); article.setPath(request.path()); article.setSearchStatus(DomainEnums.SearchStatus.PENDING);
        LawArticle saved = articles.save(article);
        search.index(saved);
        audit.record(actor, "ARTICLE_UPDATED", "ARTICLE", id, request.articleNo(), http);
        return saved;
    }

    public void deleteArticle(String id, AuthPrincipal actor, HttpServletRequest http) {
        LawArticle article = articles.findByIdAndDeletedFalse(id).orElseThrow(() -> ApiException.notFound("条文不存在"));
        article.setDeleted(true); articles.save(article); search.delete(id);
        audit.record(actor, "ARTICLE_DELETED", "ARTICLE", id, article.getArticleNo(), http);
    }

    public ApiDtos.ImportPreview preview(MultipartFile file) {
        validateFile(file);
        try {
            String text = new String(file.getBytes(), StandardCharsets.UTF_8);
            return file.getOriginalFilename().toLowerCase().endsWith(".json") ? parseJson(text) : parseText(text);
        } catch (Exception ex) {
            throw ApiException.badRequest("无法解析导入文件：" + ex.getMessage());
        }
    }

    public LawDocument importFile(MultipartFile file, AuthPrincipal actor, HttpServletRequest http) {
        ApiDtos.ImportPreview preview = preview(file);
        LawDocument law = create(new ApiDtos.LawRequest(preview.title(), preview.issuingAuthority(), null, null,
                DomainEnums.LawStatus.DRAFT, "由 " + file.getOriginalFilename() + " 导入", List.of("待复核")), actor, http);
        for (ApiDtos.ArticleRequest article : preview.articles()) addArticle(law.getId(), article, actor, http);
        audit.record(actor, "LAW_IMPORTED", "LAW", law.getId(), "导入条文 " + preview.articles().size() + " 条", http);
        return law;
    }

    private LawDocument apply(LawDocument law, ApiDtos.LawRequest request) {
        law.setTitle(request.title().trim()); law.setIssuingAuthority(request.issuingAuthority().trim());
        law.setDocumentNumber(request.documentNumber()); law.setEffectiveDate(request.effectiveDate()); law.setStatus(request.status());
        law.setSummary(request.summary()); law.setKeywords(request.keywords() == null ? new ArrayList<>() : new ArrayList<>(request.keywords()));
        return law;
    }

    private ApiDtos.ImportPreview parseText(String text) {
        String normalized = text.replace("\r\n", "\n").trim();
        String title = normalized.lines().findFirst().orElse("未命名法律").trim();
        Matcher matcher = ARTICLE.matcher(normalized);
        List<Integer> starts = new ArrayList<>(); List<String> nos = new ArrayList<>(); List<String> headings = new ArrayList<>();
        while (matcher.find()) { starts.add(matcher.start()); nos.add(matcher.group(1)); headings.add(matcher.group(2).trim()); }
        List<ApiDtos.ArticleRequest> result = new ArrayList<>();
        for (int i = 0; i < starts.size(); i++) {
            int start = starts.get(i); int end = i + 1 < starts.size() ? starts.get(i + 1) : normalized.length();
            String block = normalized.substring(start, end).trim();
            String body = block.substring(Math.min(block.length(), nos.get(i).length())).trim();
            result.add(new ApiDtos.ArticleRequest(nos.get(i), headings.get(i), body, i + 1, "/" + (i + 1)));
        }
        if (result.isEmpty()) result.add(new ApiDtos.ArticleRequest("第1条", null, normalized, 1, "/1"));
        return new ApiDtos.ImportPreview(title, "待补充", result, starts.isEmpty() ? List.of("未识别到条文编号，全文作为单条导入") : List.of());
    }

    private ApiDtos.ImportPreview parseJson(String text) throws Exception {
        JsonNode root = mapper.readTree(text);
        String title = root.path("title").asText("未命名法律");
        String authority = root.path("issuingAuthority").asText("待补充");
        List<ApiDtos.ArticleRequest> result = new ArrayList<>();
        int order = 1;
        for (JsonNode node : root.path("articles")) {
            result.add(new ApiDtos.ArticleRequest(node.path("articleNo").asText("第" + order + "条"),
                    node.path("heading").asText(null), node.path("content").asText(), order, "/" + order)); order++;
        }
        if (result.isEmpty()) throw new IllegalArgumentException("articles 不能为空");
        return new ApiDtos.ImportPreview(title, authority, result, List.of());
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) throw ApiException.badRequest("请选择导入文件");
        String name = Optional.ofNullable(file.getOriginalFilename()).orElse("").toLowerCase();
        if (!name.endsWith(".txt") && !name.endsWith(".json")) throw ApiException.badRequest("仅支持 UTF-8 TXT 或 JSON 文件");
        if (file.getSize() > 1024 * 1024) throw ApiException.badRequest("文件不能超过 1MB");
    }
}
