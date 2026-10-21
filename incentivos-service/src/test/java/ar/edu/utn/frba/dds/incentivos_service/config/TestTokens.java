package ar.edu.utn.frba.dds.incentivos_service.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/** Hace de auth-service en los tests: genera claves, publica el JWKS y firma tokens. */
final class TestTokens {
    static final String ISSUER = "http://localhost:8085";
    static final String AUDIENCE = "donatrack-api";

    private final RSAKey key;
    private final HttpServer jwks;

    TestTokens() {
        try {
            key = new RSAKeyGenerator(2048).keyID("test-key").generate();
            jwks = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            byte[] body = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            jwks.createContext("/oauth2/jwks", exchange -> {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            jwks.start();
        } catch (JOSEException | IOException e) {
            throw new IllegalStateException(e);
        }
    }

    String jwkSetUri() { return "http://127.0.0.1:" + jwks.getAddress().getPort() + "/oauth2/jwks"; }

    void stop() { jwks.stop(0); }

    /** Token firmado con la clave publicada en el JWKS. */
    /** Las personas llevan business_id (por defecto 1); los servicios no tienen perfil de negocio. */
    String token(String role) { return token(role, role == null || role.equals("SERVICE") ? null : "1"); }

    String token(String role, String businessId) {
        return token(key, ISSUER, AUDIENCE, role, businessId, Instant.now().plusSeconds(300));
    }

    /** Mismo kid pero otra clave: simula un token falsificado. */
    String forged(String role) {
        try {
            return token(new RSAKeyGenerator(2048).keyID(key.getKeyID()).generate(), ISSUER, AUDIENCE, role, "1",
                    Instant.now().plusSeconds(300));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    String token(String issuer, String audience, String role, Instant expiresAt) {
        return token(key, issuer, audience, role, "1", expiresAt);
    }

    private static String token(RSAKey signer, String issuer, String audience, String role, String businessId,
                                Instant expiresAt) {
        try {
            JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder().subject("test").issuer(issuer).audience(audience)
                    .claim("role", role).issueTime(Date.from(Instant.now().minusSeconds(5)))
                    .expirationTime(Date.from(expiresAt));
            if (businessId != null) builder.claim("business_id", businessId);
            JWTClaimsSet claims = builder.build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signer.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(signer));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }
}
