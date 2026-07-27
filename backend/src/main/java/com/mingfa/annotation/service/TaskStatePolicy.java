package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.DomainEnums;
import com.mingfa.annotation.web.ApiException;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class TaskStatePolicy {
    public void assertEditable(DomainEnums.TaskStatus status) {
        if (!Set.of(DomainEnums.TaskStatus.ASSIGNED, DomainEnums.TaskStatus.IN_PROGRESS,
                DomainEnums.TaskStatus.REJECTED).contains(status)) {
            throw ApiException.conflict("当前任务状态不允许修改标注");
        }
    }

    public DomainEnums.TaskStatus afterSave(DomainEnums.TaskStatus status) {
        return status == DomainEnums.TaskStatus.ASSIGNED || status == DomainEnums.TaskStatus.REJECTED
                ? DomainEnums.TaskStatus.IN_PROGRESS : status;
    }

    public void assertSubmittable(DomainEnums.TaskStatus status) {
        if (status != DomainEnums.TaskStatus.IN_PROGRESS) throw ApiException.conflict("只有进行中的任务可以提交");
    }

    public void assertReviewable(DomainEnums.TaskStatus status) {
        if (status != DomainEnums.TaskStatus.SUBMITTED) throw ApiException.conflict("只有已提交任务可以审核");
    }

    public DomainEnums.TaskStatus afterReview(DomainEnums.ReviewDecision decision) {
        return decision == DomainEnums.ReviewDecision.APPROVE
                ? DomainEnums.TaskStatus.APPROVED : DomainEnums.TaskStatus.REJECTED;
    }

    public void assertCancellable(DomainEnums.TaskStatus status) {
        if (Set.of(DomainEnums.TaskStatus.SUBMITTED, DomainEnums.TaskStatus.APPROVED).contains(status)) {
            throw ApiException.conflict("已提交或已通过的任务不能取消");
        }
    }
}
