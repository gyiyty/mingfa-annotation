package com.mingfa.annotation.web;

import com.mingfa.annotation.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {
    private final SearchService service;
    @GetMapping public List<SearchService.SearchResult> search(@RequestParam(defaultValue="") String q,
            @RequestParam(required=false) String lawId, @RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size) { return service.search(q, lawId, page, size); }
}
