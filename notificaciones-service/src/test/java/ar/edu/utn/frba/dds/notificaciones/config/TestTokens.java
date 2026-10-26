package ar.edu.utn.frba.dds.notificaciones.config;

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
    String token(String role) { return token(key, ISSUER, AUDIENCE, role, Instant.now().plusSeconds(300)); }

    /** Token de una persona: el rol y el id de su perfil (business_id), como los emite el auth-service. */
    String token(String role, long businessId) {
        return token(key, ISSUER, AUDIENCE, role, Instant.now().plusSeconds(300), String.valueOf(businessId));
    }

    /** Mismo kid pero otra clave: simula un token falsificado. */
    String forged(String role) {
        try {
            return token(new RSAKeyGenerator(2048).keyID(key.getKeyID()).generate(), ISSUER, AUDIENCE, role,
                    Instant.now().plusSeconds(300));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    String token(String issuer, String audience, String role, Instant expiresAt) {
        return token(key, issuer, audience, role, expiresAt);
    }

    private static String token(RSAKey signer, String issuer, String audience, String role, Instant expiresAt) {
        return token(signer, issuer, audience, role, expiresAt, null);
    }

    private static String token(RSAKey signer, String issuer, String audience, String role, Instant expiresAt,
                                String businessId) {
        try {
            JWTClaimsSet claims = new JWTClaimsSet.Builder().subject("test").issuer(issuer).audience(audience)
                    .claim("role", role).claim("business_id", businessId).issueTime(Date.from(Instant.now().minusSeconds(5)))
                    .expirationTime(Date.from(expiresAt)).build();
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signer.getKeyID()).build(), claims);
            jwt.sign(new RSASSASigner(signer));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }
}
