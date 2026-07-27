package com.mingfa.annotation.security;

import com.mingfa.annotation.domain.DomainEnums;

import java.io.Serializable;

public record AuthPrincipal(String id, String username, String displayName, DomainEnums.Role role,
                            boolean mustChangePassword) implements Serializable {
}
