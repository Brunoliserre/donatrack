package ar.edu.utn.frba.dds.auth;

import ar.edu.utn.frba.dds.auth.accounts.AccountRepository;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth-tests;DB_CLOSE_DELAY=-1",
        "auth.client-secret=test-only-client-secret-at-least-32-characters",
        "auth.service-client-secret=test-only-service-secret-at-least-32-characters",
        "auth.bootstrap.email=", "auth.bootstrap.password=", "auth.bootstrap.business-id=0"})
@AutoConfigureMockMvc
class AuthIntegrationTest {
    static final String SECRET = "test-only-client-secret-at-least-32-characters";
    static final String PASSWORD = "Correct-password-2026!";
    static final HttpServer API;
    static final String KEY;
    static final List<String> requests = new CopyOnWriteArrayList<>();
    static final List<String> authorizations = new CopyOnWriteArrayList<>();
    static volatile boolean unavailable;
    /** La API responde 400: rechazó los datos y no creó nada. */
    static volatile boolean rejected;
    static {
        try {
            KEY = Files.createTempDirectory("donatrack-auth-test").resolve("signing.jwk").toString();
            API = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            API.createContext("/oauth2/token", exchange -> {
                byte[] bytes = ("{\"access_token\":\"tok-1\",\"token_type\":\"Bearer\",\"expires_in\":300,"
                        + "\"scope\":\"donatrack.internal\"}").getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                exchange.getResponseBody().write(bytes); exchange.close();
            });
            API.createContext("/", exchange -> {
                authorizations.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
                requests.add(exchange.getRequestURI().getPath() + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                byte[] bytes = (unavailable || rejected ? "{}" : "{\"id\":42}").getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(unavailable ? 503 : rejected ? 400 : 200, bytes.length);
                exchange.getResponseBody().write(bytes); exchange.close();
            });
            API.start();
        } catch (Exception e) { throw new ExceptionInInitializerError(e); }
    }
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("auth.signing-key-path", () -> KEY);
        registry.add("auth.donaciones-url", () -> "http://127.0.0.1:" + API.getAddress().getPort());
        registry.add("auth.logistica-url", () -> "http://127.0.0.1:" + API.getAddress().getPort());
        registry.add("auth.notificaciones-url", () -> "http://127.0.0.1:" + API.getAddress().getPort());
        registry.add("auth.service-token-uri", () -> "http://127.0.0.1:" + API.getAddress().getPort() + "/oauth2/token");
    }
    @Autowired MockMvc mvc;
    @Autowired AccountRepository accounts;
    @Autowired PasswordEncoder passwords;
    @Autowired ObjectMapper json;
    @Autowired JwtDecoder decoder;
    @Autowired RSAKey key;
    @BeforeEach void reset() { requests.clear(); authorizations.clear(); unavailable = false; rejected = false; }
    @AfterAll static void stop() throws Exception { API.stop(0); Files.deleteIfExists(java.nio.file.Path.of(KEY)); }

    String email() { return UUID.randomUUID() + "@example.org"; }
    String account(String email, String role) {
        String id = accounts.reserve(email, passwords.encode(PASSWORD), "Usuario de prueba");
        accounts.activate(id, role, 42); return id;
    }
    MockHttpServletRequestBuilder registration(String email, String role) {
        return registration(email, role, "1990-05-10");
    }
    MockHttpServletRequestBuilder registration(String email, String role, String fechaNacimiento) {
        return post("/auth/registro").with(csrf()).param("role", role).param("persona", "humana")
                .param("nombre", "Ana").param("apellido", "Pérez").param("documento", "12345678")
                // Una entidad usa la razón social; a un donante persona humana no le hace falta.
                .param("razonSocial", "Organización de prueba")
                .param("fechaNacimiento", fechaNacimiento)
                .param("direccion", "Medrano 951").param("email", email)
                .param("password", PASSWORD).param("confirmPassword", PASSWORD);
    }
    @Test void originalLoginAndRegistrationAreRenderedByAuth() throws Exception {
        mvc.perform(get("/auth/login")).andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"auth-shell\"")))
                .andExpect(content().string(containsString("name=\"password\"")));
        mvc.perform(get("/auth/registro?role=ENTIDAD")).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"contacts\"")))
                .andExpect(content().string(containsString("id=\"fechaNacimiento\"")))
                .andExpect(content().string(containsString("id=\"pass2\"")));
    }
    @Test void createsDonorAccountWithHashAndServerAssignedProfile() throws Exception {
        String email = email();
        mvc.perform(registration(email, "DONANTE").param("businessId", "999"))
                .andExpect(redirectedUrl("/auth/login?role=DONANTE"));
        var account = accounts.byEmail(email.toUpperCase(Locale.ROOT)).orElseThrow();
        assertThat(account.status()).isEqualTo("ACTIVE"); assertThat(account.role()).isEqualTo("DONANTE");
        assertThat(account.businessId()).isEqualTo(42); assertThat(account.passwordHash()).doesNotContain(PASSWORD);
        assertThat(passwords.matches(PASSWORD, account.passwordHash())).isTrue();
        assertThat(requests).hasSize(1); assertThat(requests.getFirst()).startsWith("/donantes ")
                .contains("\"fechaNacimiento\":\"1990-05-10\"").doesNotContain(PASSWORD);
    }
    @Test void profileProvisioningSendsServiceToken() throws Exception {
        mvc.perform(registration(email(), "DONANTE")).andExpect(redirectedUrl("/auth/login?role=DONANTE"));
        // La API de donaciones recibe el token de servicio: el alta ocurre antes de que exista un usuario.
        assertThat(authorizations).containsExactly("Bearer tok-1");
    }
    @Test void entityRegistrationIsOpenAndUsesEntityApi() throws Exception {
        String email = email();
        mvc.perform(registration(email, "ENTIDAD")).andExpect(redirectedUrl("/auth/login?role=ENTIDAD"));
        assertThat(accounts.byEmail(email).orElseThrow().role()).isEqualTo("ENTIDAD");
        assertThat(requests.getFirst()).startsWith("/entidades-beneficiarias ");
    }
    @Test void duplicateEmailDoesNotCreateSecondBusinessProfile() throws Exception {
        String email = email(); account(email, "DONANTE");
        mvc.perform(registration(email.toUpperCase(Locale.ROOT), "ENTIDAD"))
                .andExpect(status().isOk()).andExpect(model().attributeHasErrors("registrationForm"));
        assertThat(requests).isEmpty();
    }
    @Test void forbidsAdminSelfRegistrationAndNeverEchoesPasswords() throws Exception {
        mvc.perform(registration(email(), "ADMIN")).andExpect(status().isOk())
                .andExpect(model().attributeHasErrors("registrationForm"))
                .andExpect(content().string(not(containsString(PASSWORD))));
        assertThat(requests).isEmpty();
    }
    @Test void invalidPasswordConfirmationDoesNotProvisionAnything() throws Exception {
        mvc.perform(registration(email(), "DONANTE").param("confirmPassword", "different"))
                .andExpect(status().isOk()).andExpect(model().attributeHasErrors("registrationForm"));
        assertThat(requests).isEmpty();
    }
    @Test void futureBirthDateDoesNotProvisionAnything() throws Exception {
        mvc.perform(registration(email(), "DONANTE", "2999-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "fechaNacimiento"))
                .andExpect(content().string(containsString("id=\"fechaNacimiento-error\"")))
                .andExpect(content().string(containsString("La fecha de nacimiento no puede ser posterior a hoy.")));
        assertThat(requests).isEmpty();
    }
    @Test void underageBirthDateDoesNotProvisionAnything() throws Exception {
        String minor = java.time.LocalDate.now().minusYears(18).plusDays(1).toString();
        mvc.perform(registration(email(), "DONANTE", minor))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "fechaNacimiento"))
                .andExpect(content().string(containsString("id=\"fechaNacimiento-error\"")))
                .andExpect(content().string(containsString("Tenés que ser mayor de 18 años para registrarte.")));
        assertThat(requests).isEmpty();
    }
    @Test void exactlyEighteenYearsOldCanRegister() throws Exception {
        String adult = java.time.LocalDate.now().minusYears(18).toString();
        mvc.perform(registration(email(), "DONANTE", adult))
                .andExpect(redirectedUrl("/auth/login?role=DONANTE"));
        assertThat(requests).hasSize(1);
    }
    @Test void implausiblyOldBirthDateDoesNotProvisionAnything() throws Exception {
        mvc.perform(registration(email(), "DONANTE", "1000-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "fechaNacimiento"))
                .andExpect(content().string(containsString("id=\"fechaNacimiento-error\"")))
                .andExpect(content().string(containsString("no puede superar los 120 años")));
        assertThat(requests).isEmpty();
    }
    @Test void olderThanMaximumAgeDoesNotProvisionAnything() throws Exception {
        String tooOld = java.time.LocalDate.now().minusYears(121).toString();
        mvc.perform(registration(email(), "DONANTE", tooOld))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "fechaNacimiento"))
                .andExpect(content().string(containsString("no puede superar los 120 años")));
        assertThat(requests).isEmpty();
    }
    @Test void maximumAgeBoundaryCanRegister() throws Exception {
        String oldest = java.time.LocalDate.now().minusYears(120).toString();
        mvc.perform(registration(email(), "DONANTE", oldest))
                .andExpect(redirectedUrl("/auth/login?role=DONANTE"));
        assertThat(requests).hasSize(1);
    }
    @Test void profileFailureLeavesAccountDisabledAndDoesNotBlindlyRetry() throws Exception {
        unavailable = true; String email = email();
        mvc.perform(registration(email, "DONANTE")).andExpect(status().isOk())
                .andExpect(content().string(containsString("La cuenta no está habilitada")));
        assertThat(accounts.byEmail(email).orElseThrow().status()).isEqualTo("PROVISIONING_FAILED");
        mvc.perform(registration(email, "DONANTE")).andExpect(status().isOk());
        assertThat(requests).hasSize(1);
        mvc.perform(post("/auth/login").with(csrf()).param("email", email).param("password", PASSWORD)
                .param("role", "DONANTE")).andExpect(redirectedUrl("/auth/login?error&role=DONANTE"));
    }
    @Test void passwordIsValidatedAndRoleTabCannotElevatePrivileges() throws Exception {
        String email = email(); String id = account(email, "DONANTE");
        mvc.perform(post("/auth/login").with(csrf()).param("email", email).param("password", "wrong")
                .param("role", "DONANTE")).andExpect(redirectedUrl("/auth/login?error&role=DONANTE"));
        // La pestaña de otro rol no da ese rol: se rechaza el ingreso.
        mvc.perform(post("/auth/login").with(csrf()).param("email", email).param("password", PASSWORD)
                .param("role", "ADMIN")).andExpect(redirectedUrl("/auth/login?error=rol&role=ADMIN"));
        var result = mvc.perform(post("/auth/login").with(csrf()).param("email", email)
                .param("password", PASSWORD).param("role", "DONANTE"))
                .andExpect(status().is3xxRedirection()).andReturn();
        var context = (org.springframework.security.core.context.SecurityContext) result.getRequest().getSession()
                .getAttribute("SPRING_SECURITY_CONTEXT");
        assertThat(context.getAuthentication().getName()).isEqualTo(id);
        assertThat(context.getAuthentication().getAuthorities()).extracting("authority")
                .contains("ROLE_DONANTE").doesNotContain("ROLE_ADMIN", "ROLE_ENTIDAD");
        mvc.perform(post("/auth/login").param("email", email).param("password", PASSWORD)).andExpect(status().isForbidden());
    }
    @Test void discoveryAndJwksPublishOnlyPublicSigningMaterial() throws Exception {
        mvc.perform(get("/.well-known/openid-configuration")).andExpect(status().isOk())
                .andExpect(jsonPath("$.issuer").value("http://localhost:8085"));
        mvc.perform(get("/oauth2/jwks")).andExpect(status().isOk()).andExpect(jsonPath("$.keys[0].n").exists())
                .andExpect(jsonPath("$.keys[0].d").doesNotExist()).andExpect(jsonPath("$.keys[0].p").doesNotExist());
    }
    String code(String id, String verifier) throws Exception {
        var login = mvc.perform(post("/auth/login").with(csrf())
                .param("email", accounts.byId(id).orElseThrow().email()).param("password", PASSWORD)
                .param("role", accounts.byId(id).orElseThrow().role()))
                .andExpect(status().is3xxRedirection()).andReturn();
        return code((org.springframework.mock.web.MockHttpSession) login.getRequest().getSession(false), verifier);
    }
    /** El código de autorización para la web, con la sesión ya autenticada en el auth. */
    String code(org.springframework.mock.web.MockHttpSession session, String verifier) throws Exception {
        String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
                java.security.MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
        String location = mvc.perform(get("/oauth2/authorize").session(session)
                .queryParam("client_id", "donatrack-web").queryParam("response_type", "code")
                .queryParam("redirect_uri", "http://localhost:8080/login/oauth2/code/donatrack")
                .queryParam("scope", "openid profile donatrack.api").queryParam("state", "test-state").queryParam("nonce", "test-nonce")
                .queryParam("code_challenge", challenge).queryParam("code_challenge_method", "S256"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        String code = UriComponentsBuilder.fromUriString(location).build().getQueryParams().getFirst("code");
        assertThat(code).isNotBlank(); return java.net.URLDecoder.decode(code, StandardCharsets.UTF_8);
    }
    MockHttpServletRequestBuilder exchange(String code, String verifier) {
        return post("/oauth2/token").with(httpBasic("donatrack-web", SECRET))
                .formField("grant_type", "authorization_code").formField("code", code).formField("code_verifier", verifier)
                .formField("redirect_uri", "http://localhost:8080/login/oauth2/code/donatrack");
    }
    @Test void authorizationCodeIssuesShortJwtAndRotatesRefreshTokens() throws Exception {
        String id = account(email(), "DONANTE"); String verifier = "a".repeat(64); String code = code(id, verifier);
        var response = mvc.perform(exchange(code, verifier)).andExpect(status().isOk()).andReturn().getResponse();
        var body = json.readTree(response.getContentAsString());
        var jwt = decoder.decode(body.get("access_token").asText());
        assertThat(jwt.getSubject()).isEqualTo(id); assertThat(jwt.getAudience()).containsExactly("donatrack-api");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("DONANTE");
        assertThat(jwt.getClaimAsString("business_id")).isEqualTo("42");
        assertThat(jwt.getExpiresAt().getEpochSecond() - jwt.getIssuedAt().getEpochSecond()).isEqualTo(300);
        var idToken = decoder.decode(body.get("id_token").asText());
        assertThat(idToken.getAudience()).contains("donatrack-web"); assertThat(idToken.getClaimAsString("nonce")).isEqualTo("test-nonce");
        mvc.perform(exchange(code, verifier)).andExpect(status().isBadRequest());
        // Usar una autorización nueva: el replay de un código invalida sus tokens asociados.
        var fresh = json.readTree(mvc.perform(exchange(code(id, verifier), verifier)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        String refresh = fresh.get("refresh_token").asText();
        var renewed = json.readTree(mvc.perform(post("/oauth2/token").with(httpBasic("donatrack-web", SECRET))
                .formField("grant_type", "refresh_token").formField("refresh_token", refresh)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(renewed.get("refresh_token").asText()).isNotEqualTo(refresh);
        mvc.perform(post("/oauth2/token").with(httpBasic("donatrack-web", SECRET))
                .formField("grant_type", "refresh_token").formField("refresh_token", refresh)).andExpect(status().isBadRequest());
        String rotated = renewed.get("refresh_token").asText();
        mvc.perform(post("/oauth2/revoke").with(httpBasic("donatrack-web", SECRET)).formField("token", rotated))
                .andExpect(status().isOk());
        mvc.perform(post("/oauth2/token").with(httpBasic("donatrack-web", SECRET))
                .formField("grant_type", "refresh_token").formField("refresh_token", rotated)).andExpect(status().isBadRequest());
    }
    static final String SERVICE_SECRET = "test-only-service-secret-at-least-32-characters";

    @Test void serviceClientCredentialsIssueTokenWithoutBusinessProfile() throws Exception {
        var body = json.readTree(mvc.perform(post("/oauth2/token").with(httpBasic("donatrack-service", SERVICE_SECRET))
                .formField("grant_type", "client_credentials").formField("scope", "donatrack.internal"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        var jwt = decoder.decode(body.get("access_token").asText());
        assertThat(jwt.getSubject()).isEqualTo("donatrack-service");
        assertThat(jwt.getAudience()).containsExactly("donatrack-api");
        assertThat(jwt.getClaimAsString("role")).isEqualTo("SERVICE");
        assertThat(jwt.getClaimAsStringList("scope")).containsExactly("donatrack.internal");
        assertThat(jwt.hasClaim("business_id")).isFalse();
        assertThat(body.has("refresh_token")).isFalse();
    }
    @Test void serviceClientWithWrongSecretIsRejected() throws Exception {
        mvc.perform(post("/oauth2/token").with(httpBasic("donatrack-service", "x".repeat(40)))
                .formField("grant_type", "client_credentials").formField("scope", "donatrack.internal"))
                .andExpect(status().isUnauthorized());
    }
    @Test void serviceClientCannotUseUserGrants() throws Exception {
        mvc.perform(post("/oauth2/token").with(httpBasic("donatrack-service", SERVICE_SECRET))
                .formField("grant_type", "authorization_code").formField("code", "cualquiera")
                .formField("redirect_uri", "http://localhost:8080/login/oauth2/code/donatrack"))
                .andExpect(status().isBadRequest());
    }
    @Test void wrongPkceVerifierIsRejected() throws Exception {
        String id = account(email(), "DONANTE"); String code = code(id, "a".repeat(64));
        mvc.perform(exchange(code, "b".repeat(64))).andExpect(status().isBadRequest());
    }
    @Test void expiredSignedJwtIsRejected() throws Exception {
        SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                new JWTClaimsSet.Builder().subject("user").issuer("http://localhost:8085")
                        .audience("donatrack-api").issueTime(Date.from(Instant.now().minusSeconds(600)))
                        .expirationTime(Date.from(Instant.now().minusSeconds(300))).build());
        token.sign(new RSASSASigner(key));
        assertThatThrownBy(() -> decoder.decode(token.serialize())).isInstanceOf(org.springframework.security.oauth2.jwt.JwtValidationException.class);
    }

    // ---- alta de choferes: la pide la web con el token de la persona administradora

    private String apiToken(String role, String audience) throws Exception {
        SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(),
                new JWTClaimsSet.Builder().subject("admin").issuer("http://localhost:8085").audience(audience)
                        .claim("role", role).claim("business_id", "1")
                        .issueTime(Date.from(Instant.now().minusSeconds(5)))
                        .expirationTime(Date.from(Instant.now().plusSeconds(300))).build());
        token.sign(new RSASSASigner(key));
        return token.serialize();
    }
    private MockHttpServletRequestBuilder altaChofer(String bearer, String email) {
        var request = post("/api/choferes").contentType("application/json")
                .content("{\"nombre\":\"Ana Chofer\",\"email\":\"" + email + "\",\"camionId\":\"cam-1\"}");
        return bearer == null ? request : request.header("Authorization", "Bearer " + bearer);
    }
    @Test void adminCreatesDriverAccountWithATemporaryPasswordShownOnce() throws Exception {
        String email = email();
        String body = mvc.perform(altaChofer(apiToken("ADMIN", "donatrack-api"), email.toUpperCase(Locale.ROOT)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        var respuesta = json.readTree(body);
        String temporal = respuesta.get("passwordTemporal").asText();
        assertThat(respuesta.get("choferId").asLong()).isEqualTo(42);
        assertThat(temporal).hasSizeGreaterThanOrEqualTo(12);

        var account = accounts.byEmail(email).orElseThrow();
        assertThat(account.status()).isEqualTo("ACTIVE"); assertThat(account.role()).isEqualTo("CHOFER");
        assertThat(account.businessId()).isEqualTo(42);
        assertThat(account.passwordHash()).doesNotContain(temporal);
        assertThat(passwords.matches(temporal, account.passwordHash())).isTrue();
        assertThat(requests).singleElement().satisfies(r -> assertThat(r).startsWith("/choferes ")
                .contains("\"camionId\":\"cam-1\"", "\"email\":\"" + email + "\""));
        assertThat(authorizations).containsExactly("Bearer tok-1");
    }
    @Test void onlyAnAdminTokenForThisApiCanCreateDrivers() throws Exception {
        mvc.perform(altaChofer(null, email())).andExpect(status().isUnauthorized());
        mvc.perform(altaChofer(apiToken("DONANTE", "donatrack-api"), email())).andExpect(status().isForbidden());
        mvc.perform(altaChofer(apiToken("CHOFER", "donatrack-api"), email())).andExpect(status().isForbidden());
        mvc.perform(altaChofer(apiToken("ADMIN", "otra-api"), email())).andExpect(status().isUnauthorized());
        assertThat(requests).isEmpty();
    }
    @Test void aDriverRejectedByLogisticsFreesTheEmail() throws Exception {
        String email = email();
        rejected = true;
        mvc.perform(altaChofer(apiToken("ADMIN", "donatrack-api"), email)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("Logística rechazó")));
        assertThat(accounts.byEmail(email)).isEmpty();
        rejected = false;
        mvc.perform(altaChofer(apiToken("ADMIN", "donatrack-api"), email)).andExpect(status().isCreated());
    }
    @Test void aDriverWhoseProfileMayExistStaysDisabled() throws Exception {
        String email = email();
        unavailable = true;
        mvc.perform(altaChofer(apiToken("ADMIN", "donatrack-api"), email)).andExpect(status().isBadRequest());
        assertThat(accounts.byEmail(email).orElseThrow().status()).isEqualTo("PROVISIONING_FAILED");
    }
    @Test void anExistingEmailCannotBecomeADriver() throws Exception {
        String email = email();
        account(email, "DONANTE");
        mvc.perform(altaChofer(apiToken("ADMIN", "donatrack-api"), email)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Ese correo ya tiene una cuenta."));
        assertThat(requests).isEmpty();
    }
    @Test void theLoginHasADriverTabButNoDriverRegistration() throws Exception {
        mvc.perform(get("/auth/login?role=CHOFER")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ingresar como chofer")))
                .andExpect(content().string(containsString("Las cuentas")));
        mvc.perform(get("/auth/registro?role=CHOFER")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("value=\"CHOFER\""))));
    }

    // --- Donante registrado por la administración: cuenta invitada y link de primer ingreso ---
    @Autowired ar.edu.utn.frba.dds.auth.google.GoogleLoginHandler google;

    private MockHttpServletRequestBuilder invitacion(String bearer, String email, long donanteId) {
        return post("/api/invitaciones").header("Authorization", "Bearer " + bearer).contentType("application/json")
                .content("{\"email\":\"" + email + "\",\"nombre\":\"Ana Depósito\",\"donanteId\":" + donanteId + "}");
    }
    private String token(String link) {
        return UriComponentsBuilder.fromUriString(link).build().getQueryParams().getFirst("token");
    }
    @Test void theDepositDonorChoosesItsPasswordFromTheWelcomeLink() throws Exception {
        String email = email();
        String body = mvc.perform(invitacion(apiToken("SERVICE", "donatrack-api"), email, 77))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String link = json.readTree(body).get("link").asText();
        assertThat(link).startsWith("http://localhost:8085/auth/primer-ingreso?token=");
        var cuenta = accounts.byEmail(email).orElseThrow();
        assertThat(cuenta.status()).isEqualTo("INVITED");
        assertThat(cuenta.businessId()).isEqualTo(77);
        // Hasta el primer ingreso, la cuenta no entra.
        mvc.perform(post("/auth/login").with(csrf()).param("email", email).param("password", PASSWORD)
                .param("role", "DONANTE")).andExpect(redirectedUrl("/auth/login?error&role=DONANTE"));

        mvc.perform(get("/auth/primer-ingreso").param("token", token(link))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Depósito")));
        mvc.perform(post("/auth/primer-ingreso").with(csrf()).param("token", token(link))
                        .param("password", PASSWORD).param("confirmPassword", PASSWORD))
                .andExpect(redirectedUrl("/auth/login?role=DONANTE"));
        assertThat(accounts.byEmail(email).orElseThrow().status()).isEqualTo("ACTIVE");
        mvc.perform(post("/auth/login").with(csrf()).param("email", email).param("password", PASSWORD)
                .param("role", "DONANTE")).andExpect(redirectedUrl("http://localhost:8080/oauth2/authorization/donatrack"));
        // El link sirve una sola vez.
        mvc.perform(get("/auth/primer-ingreso").param("token", token(link)))
                .andExpect(content().string(containsString("El link ya no es válido")));
    }
    @Test void onlyServicesInviteAndAnExistingAccountIsNotReplaced() throws Exception {
        String email = email(); account(email, "DONANTE");
        mvc.perform(invitacion(apiToken("ADMIN", "donatrack-api"), email(), 77)).andExpect(status().isForbidden());
        mvc.perform(invitacion(apiToken("SERVICE", "donatrack-api"), email, 77)).andExpect(status().isConflict());
    }
    @Test void selfRegistrationWithTheInvitedEmailPointsToTheWelcomeEmail() throws Exception {
        String email = email();
        mvc.perform(invitacion(apiToken("SERVICE", "donatrack-api"), email, 78)).andExpect(status().isCreated());
        mvc.perform(registration(email, "DONANTE")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ya te registraron en DonaTrack")));
        assertThat(requests).isEmpty();
    }

    // --- Ingreso con Google ---
    private org.springframework.mock.web.MockHttpServletRequest googleLogin(String sub, String email, String role,
            org.springframework.mock.web.MockHttpServletResponse response) throws Exception {
        var request = new org.springframework.mock.web.MockHttpServletRequest("GET", "/login/oauth2/code/google");
        request.getSession().setAttribute(ar.edu.utn.frba.dds.auth.google.GoogleLoginHandler.ROLE_KEY, role);
        var idToken = org.springframework.security.oauth2.core.oidc.OidcIdToken.withTokenValue("google-token")
                .subject(sub).claim("email", email).claim("email_verified", true).claim("given_name", "Ana")
                .claim("family_name", "Gómez").claim("name", "Ana Gómez")
                .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build();
        var user = new org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser(List.of(), idToken);
        google.onAuthenticationSuccess(request, response,
                new org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken(user, List.of(), "google"));
        return request;
    }
    private org.springframework.security.core.context.SecurityContext context(
            org.springframework.mock.web.MockHttpServletRequest request) {
        return (org.springframework.security.core.context.SecurityContext) request.getSession()
                .getAttribute("SPRING_SECURITY_CONTEXT");
    }
    @Test void googleWithTheEmailOfAnAccountLinksItAndLogsIn() throws Exception {
        String email = email(); String id = account(email, "DONANTE");
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var request = googleLogin("google-" + id, email, "DONANTE", response);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:8080/oauth2/authorization/donatrack");
        assertThat(context(request).getAuthentication().getName()).isEqualTo(id);
        assertThat(accounts.byGoogleSub("google-" + id)).map(AccountRepository.Account::id).contains(id);
        // Ya vinculada, otra cuenta de Google con el mismo correo no entra.
        var otra = new org.springframework.mock.web.MockHttpServletResponse();
        googleLogin("otra-" + id, email, "DONANTE", otra);
        assertThat(otra.getRedirectedUrl()).isEqualTo("/auth/login?error=google-otra&role=DONANTE");
    }
    /** Regresión: el token exige saber cuándo se autenticó la sesión (auth_time); sin eso, el ingreso con Google daba error. */
    @Test void afterGoogleTheWebGetsItsTokensForTheAccount() throws Exception {
        String email = email(); String id = account(email, "DONANTE"); String verifier = "g".repeat(64);
        var request = googleLogin("google-token-" + id, email, "DONANTE", new org.springframework.mock.web.MockHttpServletResponse());
        String code = code((org.springframework.mock.web.MockHttpSession) request.getSession(), verifier);
        var body = json.readTree(mvc.perform(exchange(code, verifier)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
        assertThat(decoder.decode(body.get("access_token").asText()).getSubject()).isEqualTo(id);
        assertThat(decoder.decode(body.get("id_token").asText()).getClaimAsInstant("auth_time")).isNotNull();
    }
    @Test void googleIsTheFirstAccessOfTheDepositDonor() throws Exception {
        String email = email();
        mvc.perform(invitacion(apiToken("SERVICE", "donatrack-api"), email, 79)).andExpect(status().isCreated());
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var request = googleLogin("google-" + email, email, "DONANTE", response);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:8080/oauth2/authorization/donatrack");
        assertThat(accounts.byEmail(email).orElseThrow().status()).isEqualTo("ACTIVE");
        assertThat(context(request).getAuthentication().getAuthorities()).extracting("authority").contains("ROLE_DONANTE").doesNotContain("ROLE_ADMIN", "ROLE_ENTIDAD");
    }
    @Test void googleDoesNotEnterAnAccountOfAnotherRole() throws Exception {
        String email = email(); account(email, "ENTIDAD");
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var request = googleLogin("google-" + email, email, "DONANTE", response);
        assertThat(response.getRedirectedUrl()).isEqualTo("/auth/login?error=rol&role=DONANTE");
        assertThat(context(request)).isNull();
    }
    @Test void googleWithoutAccountCompletesTheRegistrationWithoutPassword() throws Exception {
        String email = email();
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var request = googleLogin("google-" + email, email, "ENTIDAD", response);
        assertThat(response.getRedirectedUrl()).isEqualTo("/auth/registro/google");
        assertThat(context(request)).isNull();
        var session = (org.springframework.mock.web.MockHttpSession) request.getSession();

        mvc.perform(get("/auth/registro/google").session(session)).andExpect(status().isOk())
                .andExpect(content().string(containsString(email)))
                .andExpect(content().string(not(containsString("name=\"password\""))));
        // El correo del formulario se ignora: vale el que verificó Google.
        mvc.perform(post("/auth/registro/google").session(session).with(csrf()).param("role", "ENTIDAD")
                        .param("persona", "juridica").param("razonSocial", "Comedor Google").param("direccion", "Medrano 951")
                        .param("email", "otro@example.org").param("contacts[0].tipo", "EMAIL")
                        .param("contacts[0].detalle", email).param("defaultContact", "0"))
                .andExpect(redirectedUrl("http://localhost:8080/oauth2/authorization/donatrack"));
        var cuenta = accounts.byEmail(email).orElseThrow();
        assertThat(cuenta.status()).isEqualTo("ACTIVE");
        assertThat(cuenta.role()).isEqualTo("ENTIDAD");
        assertThat(accounts.byGoogleSub("google-" + email)).isPresent();
        assertThat(accounts.byEmail("otro@example.org")).isEmpty();
        assertThat(requests).singleElement().asString().startsWith("/entidades-beneficiarias");
    }
    @Test void withoutAPendingGoogleIdentityTheGoogleRegistrationGoesBackToLogin() throws Exception {
        mvc.perform(get("/auth/registro/google")).andExpect(redirectedUrl("/auth/login"));
    }

    // --- Recuperar la contraseña ---
    private List<String> correosDeRecuperacion() {
        return requests.stream().filter(r -> r.startsWith("/notificaciones ") && r.contains("RECUPERAR_CONTRASENA")).toList();
    }
    private String tokenDelCorreo() {
        var matcher = java.util.regex.Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(correosDeRecuperacion().getLast());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }
    @Test void theLoginLinksToPasswordRecovery() throws Exception {
        mvc.perform(get("/auth/login").param("role", "ENTIDAD")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/auth/recuperar?role=ENTIDAD")))
                .andExpect(content().string(not(containsString("La recuperación de contraseña todavía no está implementada"))));
    }
    @Test void aForgottenPasswordIsReplacedFromTheEmailedLink() throws Exception {
        String email = email(); account(email, "ENTIDAD");
        mvc.perform(post("/auth/recuperar").with(csrf()).param("email", email.toUpperCase(Locale.ROOT)))
                .andExpect(status().isOk()).andExpect(content().string(containsString("te llega un link")));
        assertThat(correosDeRecuperacion()).singleElement().asString().contains(email)
                .contains("http://localhost:8085/auth/restablecer?token=");
        String token = tokenDelCorreo();

        mvc.perform(get("/auth/restablecer").param("token", token)).andExpect(status().isOk())
                .andExpect(content().string(containsString(email)));
        mvc.perform(post("/auth/restablecer").with(csrf()).param("token", token)
                        .param("password", "Nueva-clave-2026").param("confirmPassword", "Otra-clave-2026"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Las contraseñas no coinciden")));
        mvc.perform(post("/auth/restablecer").with(csrf()).param("token", token)
                        .param("password", "Nueva-clave-2026").param("confirmPassword", "Nueva-clave-2026"))
                .andExpect(redirectedUrl("/auth/login?role=ENTIDAD"));

        mvc.perform(post("/auth/login").with(csrf()).param("email", email).param("password", PASSWORD)
                .param("role", "ENTIDAD")).andExpect(redirectedUrl("/auth/login?error&role=ENTIDAD"));
        mvc.perform(post("/auth/login").with(csrf()).param("email", email).param("password", "Nueva-clave-2026")
                .param("role", "ENTIDAD")).andExpect(redirectedUrl("http://localhost:8080/oauth2/authorization/donatrack"));
        // El link sirve una sola vez.
        mvc.perform(get("/auth/restablecer").param("token", token))
                .andExpect(content().string(containsString("El link ya no es válido")));
    }
    @Test void recoveryDoesNotRevealWhetherTheEmailHasAnAccount() throws Exception {
        mvc.perform(post("/auth/recuperar").with(csrf()).param("email", email()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("te llega un link")));
        assertThat(correosDeRecuperacion()).isEmpty();
    }
    @Test void recoveryLinksAreLimitedPerAccount() throws Exception {
        String email = email(); account(email, "DONANTE");
        for (int i = 0; i < 5; i++) mvc.perform(post("/auth/recuperar").with(csrf()).param("email", email));
        assertThat(correosDeRecuperacion()).hasSize(3);
    }
    @Test void aDepositDonorWhoLostTheWelcomeLinkGetsInByRecovery() throws Exception {
        String email = email();
        mvc.perform(invitacion(apiToken("SERVICE", "donatrack-api"), email, 80)).andExpect(status().isCreated());
        mvc.perform(post("/auth/recuperar").with(csrf()).param("email", email)).andExpect(status().isOk());
        mvc.perform(post("/auth/restablecer").with(csrf()).param("token", tokenDelCorreo())
                        .param("password", PASSWORD).param("confirmPassword", PASSWORD))
                .andExpect(redirectedUrl("/auth/login?role=DONANTE"));
        assertThat(accounts.byEmail(email).orElseThrow().status()).isEqualTo("ACTIVE");
    }

    // --- Formulario de registro: obligatorios, ayudas y formatos ---
    @Test void theRegistrationFormMarksTheRequiredFieldsAndExplainsThem() throws Exception {
        mvc.perform(get("/auth/registro")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("novalidate"))))
                .andExpect(content().string(containsString("Los campos con <span class=\"req\">*</span> son obligatorios.")))
                .andExpect(content().string(containsString("id=\"direccion-ayuda\"")))
                .andExpect(content().string(containsString("data-solo-donante")))
                .andExpect(content().string(containsString("<option value=\"WHATSAPP\">WhatsApp</option>")));
    }
    @Test void aMalformedPhoneOrDocumentIsRejectedWithoutCreatingAnything() throws Exception {
        // El helper manda un documento de 8 dígitos: sirve como DNI, pero no como CUIL.
        mvc.perform(registration(email(), "DONANTE").param("tipoDocumento", "CUIL")
                        .param("contacts[0].tipo", "WHATSAPP").param("contacts[0].detalle", "abc"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El DNI debe tener 7 u 8 dígitos")))
                .andExpect(content().string(containsString("Ingresá un teléfono válido, con código de área.")));
        assertThat(requests).isEmpty();
    }
    @Test void anEntityOnlyNeedsItsNameAddressAndContacts() throws Exception {
        String email = email();
        mvc.perform(post("/auth/registro").with(csrf()).param("role", "ENTIDAD").param("persona", "humana")
                        .param("razonSocial", "Comedor Los Pibes").param("direccion", "Medrano 951")
                        .param("email", email).param("password", PASSWORD).param("confirmPassword", PASSWORD)
                        .param("contacts[0].tipo", "EMAIL").param("contacts[0].detalle", email).param("defaultContact", "0"))
                .andExpect(status().is3xxRedirection());
        assertThat(accounts.byEmail(email).orElseThrow().role()).isEqualTo("ENTIDAD");
        assertThat(requests).singleElement().asString().startsWith("/entidades-beneficiarias")
                .contains("\"razonSocial\":\"Comedor Los Pibes\"");
    }
    @Test void loginAndRecoveryMarkTheRequiredFieldsWithoutPlaceholders() throws Exception {
        for (String pagina : new String[] {"/auth/login", "/auth/recuperar"}) {
            mvc.perform(get(pagina)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("Los campos con <span class=\"req\">*</span> son obligatorios.")))
                    .andExpect(content().string(not(containsString("placeholder=\"tu@email.com\""))));
        }
    }
}
