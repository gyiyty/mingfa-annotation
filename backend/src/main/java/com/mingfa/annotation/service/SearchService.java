package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.*;
import com.mingfa.annotation.repository.*;
import com.mingfa.annotation.search.SearchArticle;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.*;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class SearchService {
    public record SearchResult(String articleId, String lawId, String lawTitle, String issuingAuthority,
                               String articleNo, String heading, String snippet, boolean fallback) {}

    private final ElasticsearchOperations elasticsearch;
    private final LawDocumentRepository laws;
    private final LawArticleRepository articles;
    private final SearchSyncJobRepository jobs;
    private final MongoTemplate mongo;

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        try {
            IndexOperations index = elasticsearch.indexOps(SearchArticle.class);
            if (!index.exists()) index.createWithMapping();
            articles.findAll().stream().filter(article -> !article.isDeleted()).forEach(this::index);
        } catch (Exception ex) {
            log.warn("Elasticsearch is unavailable during startup: {}", ex.getMessage());
        }
    }

    public void index(LawArticle article) {
        try {
            doIndex(article);
        } catch (Exception ex) {
            article.setSearchStatus(DomainEnums.SearchStatus.FAILED);
            articles.save(article);
            enqueue(article.getId(), DomainEnums.SyncOperation.UPSERT, ex.getMessage());
        }
    }

    public void delete(String articleId) {
        try {
            elasticsearch.delete(articleId, SearchArticle.class);
        } catch (Exception ex) {
            enqueue(articleId, DomainEnums.SyncOperation.DELETE, ex.getMessage());
        }
    }

    public List<SearchResult> search(String keyword, String lawId, int page, int size) {
        String q = keyword == null ? "" : keyword.trim();
        int safeSize = Math.min(Math.max(size, 1), 50);
        try {
            Criteria criteria = new Criteria("content").matches(q)
                    .or(new Criteria("heading").matches(q))
                    .or(new Criteria("lawTitle").matches(q));
            if (lawId != null && !lawId.isBlank()) criteria = criteria.and(new Criteria("lawId").is(lawId));
            SearchHits<SearchArticle> hits = elasticsearch.search(
                    new CriteriaQuery(criteria, PageRequest.of(Math.max(page, 0), safeSize)), SearchArticle.class);
            return hits.stream().map(hit -> toResult(hit.getContent(), q, false)).toList();
        } catch (Exception ex) {
            Query query = new Query().with(PageRequest.of(Math.max(page, 0), safeSize));
            Pattern pattern = Pattern.compile(Pattern.quote(q), Pattern.CASE_INSENSITIVE);
            org.springframework.data.mongodb.core.query.Criteria criteria = new org.springframework.data.mongodb.core.query.Criteria()
                    .orOperator(org.springframework.data.mongodb.core.query.Criteria.where("content").regex(pattern),
                            org.springframework.data.mongodb.core.query.Criteria.where("heading").regex(pattern));
            if (lawId != null && !lawId.isBlank()) criteria = criteria.and("lawId").is(lawId);
            query.addCriteria(criteria.and("deleted").ne(true));
            return mongo.find(query, LawArticle.class).stream().map(article -> {
                LawDocument law = laws.findByIdAndDeletedFalse(article.getLawId()).orElse(null);
                return new SearchResult(article.getId(), article.getLawId(), law == null ? "" : law.getTitle(),
                        law == null ? "" : law.getIssuingAuthority(), article.getArticleNo(), article.getHeading(),
                        snippet(article.getContent(), q), true);
            }).toList();
        }
    }

    @Scheduled(fixedDelay = 60000)
    public void retryPending() {
        jobs.findTop50ByStatusAndNextRetryAtBeforeOrderByCreatedAtAsc(DomainEnums.SyncStatus.PENDING, Instant.now())
                .forEach(job -> {
                    try {
                        if (job.getOperation() == DomainEnums.SyncOperation.DELETE) {
                            elasticsearch.delete(job.getArticleId(), SearchArticle.class);
                        } else {
                            LawArticle article = articles.findById(job.getArticleId()).orElseThrow();
                            doIndex(article);
                        }
                        job.setStatus(DomainEnums.SyncStatus.COMPLETED);
                    } catch (Exception ex) {
                        job.setAttempts(job.getAttempts() + 1);
                        job.setError(trim(ex.getMessage()));
                        job.setNextRetryAt(Instant.now().plus(Math.min(60, job.getAttempts() * 5L), ChronoUnit.MINUTES));
                    }
                    jobs.save(job);
                });
    }

    private void enqueue(String articleId, DomainEnums.SyncOperation operation, String error) {
        jobs.save(SearchSyncJob.builder().articleId(articleId).operation(operation).status(DomainEnums.SyncStatus.PENDING)
                .attempts(0).error(trim(error)).nextRetryAt(Instant.now().plus(1, ChronoUnit.MINUTES)).build());
    }

    private void doIndex(LawArticle article) {
        LawDocument law = laws.findByIdAndDeletedFalse(article.getLawId()).orElseThrow();
        elasticsearch.save(SearchArticle.builder().id(article.getId()).lawId(law.getId()).lawTitle(law.getTitle())
                .issuingAuthority(law.getIssuingAuthority()).articleNo(article.getArticleNo()).heading(article.getHeading())
                .content(article.getContent()).orderIndex(article.getOrderIndex()).build());
        article.setSearchStatus(DomainEnums.SearchStatus.INDEXED);
        articles.save(article);
    }

    private SearchResult toResult(SearchArticle article, String q, boolean fallback) {
        return new SearchResult(article.getId(), article.getLawId(), article.getLawTitle(), article.getIssuingAuthority(),
                article.getArticleNo(), article.getHeading(), snippet(article.getContent(), q), fallback);
    }

    private String snippet(String content, String q) {
        if (content == null) return "";
        int index = q.isBlank() ? 0 : content.toLowerCase().indexOf(q.toLowerCase());
        int start = Math.max(0, index < 0 ? 0 : index - 50);
        int end = Math.min(content.length(), start + 180);
        return (start > 0 ? "..." : "") + content.substring(start, end) + (end < content.length() ? "..." : "");
    }

    private String trim(String error) {
        if (error == null) return "unknown";
        return error.substring(0, Math.min(error.length(), 500));
    }
}
