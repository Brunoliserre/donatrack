package ar.edu.utn.frba.dds.web;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PageResilienceTest {
    private static final ApiFixture API = new ApiFixture();
    @Autowired MockMvc mvc;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    ar.edu.utn.frba.dds.web.security.AccessTokenProvider tokens;
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("web.apis.donaciones", API::url);
        registry.add("web.apis.incentivos", API::url);
        registry.add("web.apis.logistica", API::url);
    }
    @AfterAll static void stop() { API.close(); }
    @BeforeEach void reset() {
        API.unavailable = false; API.empty = false; API.requests.clear();
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }
    @Test void landingRetainsOriginalSectionsAndStyles() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"stat-row\"")))
                .andExpect(content().string(containsString("id=\"donaciones-recientes\"")))
                .andExpect(content().string(containsString("id=\"mapa\"")))
                .andExpect(content().string(containsString("id=\"como-funciona\"")))
                .andExpect(content().string(containsString("class=\"cta-banner\"")))
                .andExpect(model().attribute("totalEntregadas", 1))
                .andExpect(model().attribute("totalDonantes", 1))
                .andExpect(content().string(containsString("DONANTES REGISTRADOS")))
                .andExpect(content().string(containsString("Donantes registrados en el sistema")));
        mvc.perform(get("/css/styles.css")).andExpect(content().bytes(
                java.nio.file.Files.readAllBytes(java.nio.file.Path.of("../front/css/styles.css"))));
    }
    @Test void landingMapShowsEntitiesThatConfirmedDeliveries() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"mapaEntregas\"")))
                .andExpect(content().string(containsString("data-lat=\"-34.5986\"")))
                .andExpect(content().string(containsString("data-lng=\"-58.4202\"")))
                .andExpect(content().string(containsString("1 donación recibida · 6 bienes")))
                .andExpect(content().string(containsString("/js/landing-mapa.js")))
                .andExpect(content().string(not(containsString("No se encuentran coordenadas"))));
    }
    @Test void legalPagesArePublicAndLinkedFromFooter() throws Exception {
        mvc.perform(get("/legal")).andExpect(status().isOk())
                .andExpect(content().string(containsString("<h1 id=\"legal-titulo\">Información legal</h1>")))
                .andExpect(content().string(containsString("id=\"contacto\"")))
                .andExpect(content().string(containsString("Ley 26.653")));
        mvc.perform(get("/privacidad")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Política de privacidad</h1>")))
                .andExpect(content().string(containsString("Órgano de Control de la Ley Nº 25.326")))
                .andExpect(content().string(containsString("Ley 25.326")));
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/legal\"")))
                .andExpect(content().string(containsString("href=\"/privacidad\"")))
                .andExpect(content().string(not(containsString("aún no está publicada"))));
    }
    @Test void publicNavigationWorksOutsideTheLanding() throws Exception {
        mvc.perform(get("/legal")).andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/#galeria\"")))
                .andExpect(content().string(containsString("href=\"/#donaciones-recientes\"")));
    }
    @Test void landingMapExplainsWhenDonationsApiIsDown() throws Exception {
        API.unavailable = true;
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("id=\"mapaEntregas\""))))
                .andExpect(content().string(containsString("No pudimos consultar las entregas en este momento.")));
    }
    @Test void donorCountFallsBackWhenDonationsApiIsDown() throws Exception {
        API.unavailable = true;
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(model().attribute("totalDonantes", nullValue()))
                .andExpect(model().attributeExists("totalDonantesError"))
                .andExpect(content().string(containsString("Sin conexión con el padrón de donantes")))
                .andExpect(content().string(not(containsString("must-not-be-rendered"))));
    }
    @Test void loginStartsOidcWithPkceAndRegistrationGoesToAuth() throws Exception {
        mvc.perform(get("/auth/login")).andExpect(redirectedUrl("/oauth2/authorization/donatrack"));
        mvc.perform(get("/auth/registro?role=ENTIDAD"))
                .andExpect(redirectedUrl("http://localhost:8085/auth/registro?role=ENTIDAD"));
        var redirect = mvc.perform(get("/oauth2/authorization/donatrack")).andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        assertThat(redirect).startsWith("http://localhost:8085/oauth2/authorize")
                .contains("code_challenge=", "code_challenge_method=S256", "state=", "nonce=");
    }
    @ParameterizedTest @CsvSource({"/donante/donaciones", "/admin/camiones", "/entidad/necesidades", "/donante/donaciones.html"})
    void directAccessRequiresAuthentication(String path) throws Exception {
        mvc.perform(get(path)).andExpect(redirectedUrl("/auth/login"));
        assertThat(API.requests).isEmpty();
    }
    @ParameterizedTest
    @CsvSource({"/,DONANTE,cta-banner", "/donante/donaciones,DONANTE,Mis donaciones",
            "/donante/incentivos,DONANTE,category-tracker", "/donante/seguimiento,DONANTE,map-mini",
            "/admin/camiones,ADMIN,Agregar camión",
            "/entidad/necesidades,ENTIDAD,Registrar nueva necesidad", "/entidad/donaciones,ENTIDAD,Confirmar recepción"})
    void outagesStillPreserveTheView(String path, String role, String component) throws Exception {
        API.unavailable = true;
        mvc.perform(get(path).with(oidcLogin().idToken(t -> t.claim("role", role).claim("business_id", 1L)
                        .claim("name", "Usuario real")).authorities(AuthorityUtils.createAuthorityList("ROLE_" + role))))
                .andExpect(status().isOk()).andExpect(content().string(containsString(component)))
                .andExpect(content().string(containsString("HTTP 503")))
                .andExpect(content().string(not(containsString("must-not-be-rendered"))));
    }
}
