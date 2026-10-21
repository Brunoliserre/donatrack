package ar.edu.utn.frba.dds.web;

import ar.edu.utn.frba.dds.web.security.AccessTokenProvider;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.*;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.context.request.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class OAuthTokenLifecycleTest {
    static final List<String> bodies = new CopyOnWriteArrayList<>();
    static final HttpServer SERVER;
    static volatile boolean invalid;
    static {
        try {
            SERVER = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            SERVER.createContext("/oauth2/token", exchange -> {
                bodies.add(new String(exchange.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                String json = invalid ? "{\"error\":\"invalid_grant\"}" : """
                        {"access_token":"renewed-token","token_type":"Bearer","expires_in":300,"refresh_token":"rotated-refresh","scope":"openid profile donatrack.api"}
                        """;
                byte[] bytes = json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(invalid ? 400 : 200, bytes.length);
                exchange.getResponseBody().write(bytes); exchange.close();
            });
            SERVER.start();
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("web.auth.issuer", () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
        // El token endpoint tambien lo sirve el server de prueba: la URL interna debe apuntar ahi.
        registry.add("web.auth.internal-url", () -> "http://127.0.0.1:" + SERVER.getAddress().getPort());
    }
    @Autowired AccessTokenProvider tokens;
    @Autowired ClientRegistrationRepository registrations;
    @Autowired OAuth2AuthorizedClientRepository clients;
    MockHttpServletRequest request;
    MockHttpServletResponse response;
    OAuth2AuthenticationToken authentication;

    @BeforeEach void setup() {
        bodies.clear(); invalid = false;
        request = new MockHttpServletRequest(); response = new MockHttpServletResponse(); request.getSession();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));
        var id = new OidcIdToken("id-token", Instant.now(), Instant.now().plusSeconds(300),
                java.util.Map.of("sub", "user", "role", "DONANTE", "business_id", 1L));
        var user = new DefaultOidcUser(AuthorityUtils.createAuthorityList("ROLE_DONANTE"), id);
        authentication = new OAuth2AuthenticationToken(user, user.getAuthorities(), "donatrack");
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
    @AfterEach void cleanup() { RequestContextHolder.resetRequestAttributes(); SecurityContextHolder.clearContext(); }
    @AfterAll static void stop() { SERVER.stop(0); }
    void save(Instant expiration) {
        var client = new OAuth2AuthorizedClient(registrations.findByRegistrationId("donatrack"), "user",
                new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "old-token", Instant.now().minusSeconds(600), expiration),
                new OAuth2RefreshToken("old-refresh", Instant.now().minusSeconds(600)));
        clients.saveAuthorizedClient(client, authentication, request, response);
    }
    @Test void liveAccessTokenDoesNotRefresh() {
        save(Instant.now().plusSeconds(250));
        assertThat(tokens.accessToken()).contains("old-token"); assertThat(bodies).isEmpty();
    }
    @Test void expiredTokenIsRenewedAndRotatedTokenIsKeptOnlyInSession() {
        save(Instant.now().minusSeconds(1));
        assertThat(tokens.accessToken()).contains("renewed-token");
        assertThat(tokens.accessToken()).contains("renewed-token");
        assertThat(bodies).hasSize(1); assertThat(bodies.getFirst()).contains("grant_type=refresh_token", "refresh_token=old-refresh");
        var client = clients.loadAuthorizedClient("donatrack", authentication, request);
        assertThat(client.getRefreshToken().getTokenValue()).isEqualTo("rotated-refresh");
        assertThat(response.getContentAsByteArray()).isEmpty();
    }
    @Test void invalidRefreshInvalidatesSessionInsteadOfSendingExpiredAccessToken() {
        save(Instant.now().minusSeconds(1)); invalid = true;
        var session = (MockHttpSession) request.getSession();
        assertThatThrownBy(tokens::accessToken).isInstanceOf(org.springframework.security.authentication.CredentialsExpiredException.class);
        assertThat(session.isInvalid()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
