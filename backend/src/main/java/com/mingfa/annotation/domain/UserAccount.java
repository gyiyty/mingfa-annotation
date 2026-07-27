package com.mingfa.annotation.domain;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("users")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class UserAccount extends BaseDocument {
    @Id private String id;
    @Indexed(unique = true) private String username;
    private String displayName;
    private DomainEnums.Role role;
    private String passwordHash;
    private boolean enabled;
    private boolean mustChangePassword;
    private int failedAttempts;
    private Instant lockedUntil;
}
