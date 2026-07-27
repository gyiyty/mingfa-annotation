package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.DomainEnums;
import com.mingfa.annotation.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final UserAccountRepository users;
    private final LawDocumentRepository laws;
    private final LawArticleRepository articles;
    private final AnnotationTaskRepository tasks;

    public Map<String, Long> statistics() {
        return Map.of("users", users.count(), "laws", laws.countByDeletedFalse(), "articles", articles.countByDeletedFalse(),
                "assigned", tasks.countByStatusAndDeletedFalse(DomainEnums.TaskStatus.ASSIGNED),
                "inProgress", tasks.countByStatusAndDeletedFalse(DomainEnums.TaskStatus.IN_PROGRESS),
                "pendingReview", tasks.countByStatusAndDeletedFalse(DomainEnums.TaskStatus.SUBMITTED),
                "approved", tasks.countByStatusAndDeletedFalse(DomainEnums.TaskStatus.APPROVED));
    }
}
