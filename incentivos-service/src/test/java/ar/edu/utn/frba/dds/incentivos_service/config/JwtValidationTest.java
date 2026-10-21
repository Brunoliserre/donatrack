package ar.edu.utn.frba.dds.incentivos_service.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Qué tokens acepta y cuáles rechaza el decoder real de esta API (sin Spring, con claves reales). */
class JwtValidationTest {
    static TestTokens tokens;
    static JwtDecoder decoder;

    @BeforeAll
    static void start() {
        tokens = new TestTokens();
        decoder = new ResourceServerConfig().jwtDecoder(tokens.jwkSetUri(), TestTokens.ISSUER, TestTokens.AUDIENCE);
    }

    @AfterAll
    static void stop() { tokens.stop(); }

    @Test
    void acceptsTokenIssuedByAuthService() {
        var jwt = decoder.decode(tokens.token("SERVICE"));
        assertThat(jwt.getClaimAsString("role")).isEqualTo("SERVICE");
    }

    @Test
    void rejectsTokenSignedWithAnotherKey() {
        assertThatThrownBy(() -> decoder.decode(tokens.forged("ADMIN"))).isInstanceOf(BadJwtException.class);
    }

    @Test
    void rejectsTokenFromAnotherIssuer() {
        String token = tokens.token("https://otro-emisor.example", TestTokens.AUDIENCE, "ADMIN", Instant.now().plusSeconds(300));
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void rejectsTokenForAnotherAudience() {
        String token = tokens.token(TestTokens.ISSUER, "otra-api", "ADMIN", Instant.now().plusSeconds(300));
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(BadJwtException.class)
                .hasMessageContaining("no es para esta API");
    }

    @Test
    void rejectsExpiredToken() {
        String token = tokens.token(TestTokens.ISSUER, TestTokens.AUDIENCE, "ADMIN", Instant.now().minusSeconds(120));
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(BadJwtException.class);
    }
}
