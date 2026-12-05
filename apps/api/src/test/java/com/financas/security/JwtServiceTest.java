package com.financas.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.financas.config.TimeZoneConfig;
import com.financas.user.User;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String VALID_SECRET = "test-jwt-secret-key-with-at-least-32-bytes-for-hs256";

    @Test
    void generatesAndParsesValidTokenWithTokenVersion() throws Exception {
        Clock fixedClock = Clock.fixed(Instant.parse("2027-03-10T15:00:00Z"), TimeZoneConfig.APP_ZONE_ID);
        JwtProperties properties = new JwtProperties(VALID_SECRET, 3600, "financas_token", false);
        JwtService jwtService = new JwtService(properties, fixedClock);

        User user = createUserWithId(42L, "maria@example.com", 3);
        String token = jwtService.generateToken(user);

        Optional<JwtTokenClaims> parsed = jwtService.parseToken(token);
        assertThat(parsed).isPresent();
        assertThat(parsed.get().userId()).isEqualTo(42L);
        assertThat(parsed.get().email()).isEqualTo("maria@example.com");
        assertThat(parsed.get().tokenVersion()).isEqualTo(3);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        Instant issuedAt = Instant.parse("2027-03-10T15:00:00Z");
        JwtProperties properties = new JwtProperties(VALID_SECRET, 60, "financas_token", false);
        JwtService issuer = new JwtService(properties, Clock.fixed(issuedAt, TimeZoneConfig.APP_ZONE_ID));

        User user = createUserWithId(10L, "joao@example.com", 1);
        String token = issuer.generateToken(user);

        JwtService verifierAfterExpiry = new JwtService(
                properties,
                Clock.fixed(issuedAt.plusSeconds(61), TimeZoneConfig.APP_ZONE_ID)
        );
        assertThat(verifierAfterExpiry.parseToken(token)).isEmpty();
    }

    @Test
    void rejectsTamperedOrMalformedToken() {
        Clock fixedClock = Clock.fixed(Instant.parse("2027-03-10T15:00:00Z"), TimeZoneConfig.APP_ZONE_ID);
        JwtProperties properties = new JwtProperties(VALID_SECRET, 3600, "financas_token", false);
        JwtService jwtService = new JwtService(properties, fixedClock);

        assertThat(jwtService.parseToken("invalid.token.value")).isEmpty();
        assertThat(jwtService.parseToken("")).isEmpty();
    }

    @Test
    void rejectsShortOrBlankSecret() {
        Clock clock = Clock.system(TimeZoneConfig.APP_ZONE_ID);

        assertThatThrownBy(() -> new JwtService(new JwtProperties("", 3600, "financas_token", false), clock))
                .isInstanceOf(IllegalStateException.class);

        assertThatThrownBy(() -> new JwtService(new JwtProperties("too-short", 3600, "financas_token", false), clock))
                .isInstanceOf(IllegalStateException.class);
    }

    private User createUserWithId(Long id, String email, int tokenVersion) throws Exception {
        OffsetDateTime now = OffsetDateTime.now(TimeZoneConfig.APP_ZONE_ID);
        User user = new User("Teste", email, "hashed", now);
        Field idField = User.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(user, id);
        for (int i = 1; i < tokenVersion; i++) {
            user.incrementTokenVersion(now);
        }
        return user;
    }
}
