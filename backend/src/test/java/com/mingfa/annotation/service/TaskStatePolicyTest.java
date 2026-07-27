package com.mingfa.annotation.service;

import com.mingfa.annotation.domain.DomainEnums;
import com.mingfa.annotation.web.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskStatePolicyTest {
    private final TaskStatePolicy policy = new TaskStatePolicy();

    @Test
    void editableStatesMoveToOrRemainInProgress() {
        for (DomainEnums.TaskStatus status : new DomainEnums.TaskStatus[]{
                DomainEnums.TaskStatus.ASSIGNED, DomainEnums.TaskStatus.IN_PROGRESS, DomainEnums.TaskStatus.REJECTED}) {
            assertDoesNotThrow(() -> policy.assertEditable(status));
        }
        assertEquals(DomainEnums.TaskStatus.IN_PROGRESS, policy.afterSave(DomainEnums.TaskStatus.ASSIGNED));
        assertEquals(DomainEnums.TaskStatus.IN_PROGRESS, policy.afterSave(DomainEnums.TaskStatus.REJECTED));
        assertEquals(DomainEnums.TaskStatus.IN_PROGRESS, policy.afterSave(DomainEnums.TaskStatus.IN_PROGRESS));
        assertThrows(ApiException.class, () -> policy.assertEditable(DomainEnums.TaskStatus.SUBMITTED));
    }

    @Test
    void submissionAndReviewTransitionsAreStrict() {
        assertDoesNotThrow(() -> policy.assertSubmittable(DomainEnums.TaskStatus.IN_PROGRESS));
        assertThrows(ApiException.class, () -> policy.assertSubmittable(DomainEnums.TaskStatus.ASSIGNED));
        assertDoesNotThrow(() -> policy.assertReviewable(DomainEnums.TaskStatus.SUBMITTED));
        assertThrows(ApiException.class, () -> policy.assertReviewable(DomainEnums.TaskStatus.REJECTED));
        assertEquals(DomainEnums.TaskStatus.APPROVED, policy.afterReview(DomainEnums.ReviewDecision.APPROVE));
        assertEquals(DomainEnums.TaskStatus.REJECTED, policy.afterReview(DomainEnums.ReviewDecision.REJECT));
    }

    @Test
    void submittedOrApprovedTasksCannotBeCancelled() {
        assertDoesNotThrow(() -> policy.assertCancellable(DomainEnums.TaskStatus.ASSIGNED));
        assertThrows(ApiException.class, () -> policy.assertCancellable(DomainEnums.TaskStatus.SUBMITTED));
        assertThrows(ApiException.class, () -> policy.assertCancellable(DomainEnums.TaskStatus.APPROVED));
    }
}
