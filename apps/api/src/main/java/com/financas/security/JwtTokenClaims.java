package com.financas.security;

public record JwtTokenClaims(
        Long userId,
        String email,
        int tokenVersion
) {
}
