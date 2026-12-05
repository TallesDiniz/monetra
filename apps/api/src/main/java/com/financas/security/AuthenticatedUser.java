package com.financas.security;

public record AuthenticatedUser(
        Long userId,
        String email,
        int tokenVersion
) {
}
