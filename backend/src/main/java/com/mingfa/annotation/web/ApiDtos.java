package com.mingfa.annotation.web;

import com.mingfa.annotation.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public final class ApiDtos {
    private ApiDtos() {}

    public record PageResponse<T>(List<T> items, int page, int size, long total) {
        public static <T> PageResponse<T> from(Page<T> page) {
            return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements());
        }
    }

    public record LoginRequest(@NotBlank @Size(max = 50) String username,
                               @NotBlank @Size(max = 100) String password) {}
    public record ChangePasswordRequest(@NotBlank String oldPassword,
                                        @NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{10,64}$",
                                                message = "新密码至少10位且须包含字母、数字和特殊字符") String newPassword) {}

    public record UserRequest(@NotBlank @Pattern(regexp = "^[a-zA-Z0-9._-]{3,30}$") String username,
                              @NotBlank @Size(max = 50) String displayName,
                              @NotNull DomainEnums.Role role,
                              @NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{10,64}$") String password) {}
    public record UserUpdateRequest(@NotBlank @Size(max = 50) String displayName,
                                    @NotNull DomainEnums.Role role, boolean enabled) {}
    public record ResetPasswordRequest(@NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{10,64}$") String password) {}
    public record UserView(String id, String username, String displayName, DomainEnums.Role role, boolean enabled,
                           boolean mustChangePassword, int failedAttempts, Instant lockedUntil) {
        public static UserView from(UserAccount user) {
            return new UserView(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole(), user.isEnabled(),
                    user.isMustChangePassword(), user.getFailedAttempts(), user.getLockedUntil());
        }
    }

    public record LawRequest(@NotBlank @Size(max = 200) String title,
                             @NotBlank @Size(max = 100) String issuingAuthority,
                             @Size(max = 100) String documentNumber,
                             LocalDate effectiveDate,
                             @NotNull DomainEnums.LawStatus status,
                             @Size(max = 1000) String summary,
                             @Size(max = 20) List<@Size(max = 30) String> keywords) {}
    public record ArticleRequest(@NotBlank @Size(max = 50) String articleNo,
                                 @Size(max = 200) String heading,
                                 @NotBlank @Size(max = 20000) String content,
                                 @Min(1) int orderIndex,
                                 @Size(max = 100) String path) {}
    public record ImportPreview(String title, String issuingAuthority, List<ArticleRequest> articles, List<String> warnings) {}

    public record SchemaRequest(@NotBlank @Size(max = 100) String name,
                                boolean active,
                                @NotEmpty @Size(max = 50) List<@Valid AnnotationFieldDefinition> fields) {}

    public record TaskCreateRequest(@NotBlank @Size(max = 120) String name,
                                    @NotBlank String lawId,
                                    @NotBlank String assigneeId,
                                    @NotBlank String schemaId,
                                    Instant dueAt) {}
    public record AnnotationSaveRequest(@NotNull DomainEnums.AnnotationScope scope,
                                        @NotBlank String targetId,
                                        @NotNull Map<String, Object> values,
                                        Long version) {}
    public record ReviewRequest(@NotNull DomainEnums.ReviewDecision decision,
                                @Size(max = 1000) String comment) {}
}
