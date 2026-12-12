package com.financas.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        long expirationSeconds,
        String cookieName,
        boolean cookieSecure,
        String cookieSameSite
) {
    @ConstructorBinding
    public JwtProperties {
        if (cookieSameSite == null || cookieSameSite.isBlank()) {
            cookieSameSite = cookieSecure ? "None" : "Lax";
        }
    }

    public JwtProperties(String secret, long expirationSeconds, String cookieName, boolean cookieSecure) {
        this(secret, expirationSeconds, cookieName, cookieSecure, cookieSecure ? "None" : "Lax");
    }
}
