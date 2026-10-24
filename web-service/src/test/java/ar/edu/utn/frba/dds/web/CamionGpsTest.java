package ar.edu.utn.frba.dds.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** El GPS de los camiones desde el administrador: alta con identificador y clave que se muestra una sola vez. */
@SpringBootTest
@AutoConfigureMockMvc
class CamionGpsTest {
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
        API.unavailable = false; API.empty = false;
        API.requests.clear();
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor as(String role) {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Usuario de prueba")
                .claim("role", role).claim("business_id", 1L))
                .authorities(AuthorityUtils.createAuthorityList("ROLE_" + role));
    }

    @Test void theListShowsEachTruckGpsAndWhetherItHasAKey() throws Exception {
        mvc.perform(get("/admin/camiones").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("GPS-AA")))
                .andExpect(content().string(containsString("Con clave")))
                .andExpect(content().string(containsString("Regenerar clave")))
                .andExpect(content().string(containsString("Sin GPS")))
                .andExpect(content().string(not(containsString("clave-gps-valor"))));
    }

    @Test void creatingATruckWithGpsSendsTheDevice() throws Exception {
        mvc.perform(post("/admin/camiones").with(as("ADMIN")).with(csrf())
                .param("patente", "AE111AA").param("capacidadVolumen", "20").param("altura", "3")
                .param("capacidadCarga", "1000").param("identificadorGps", "GPS-NUEVO"))
                .andExpect(redirectedUrl("/admin/camiones"));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.path()).isEqualTo("/camiones");
            assertThat(r.body()).contains("\"dispositivoGPS\":{", "\"identificador\":\"GPS-NUEVO\"", "\"activo\":true");
        });
    }

    @Test void creatingATruckWithoutGpsSendsNoDevice() throws Exception {
        mvc.perform(post("/admin/camiones").with(as("ADMIN")).with(csrf())
                .param("patente", "AE222BB").param("capacidadVolumen", "20").param("altura", "3")
                .param("capacidadCarga", "1000").param("identificadorGps", " "))
                .andExpect(redirectedUrl("/admin/camiones"))
                .andExpect(flash().attributeCount(1));   // solo "exito": no hay clave que mostrar
        assertThat(API.requests).anySatisfy(r -> assertThat(r.body()).doesNotContain("dispositivoGPS"));
    }

    @Test void anInvalidGpsIdentifierIsRejectedWithoutWriting() throws Exception {
        mvc.perform(post("/admin/camiones").with(as("ADMIN")).with(csrf())
                .param("patente", "AE333CC").param("capacidadVolumen", "20").param("altura", "3")
                .param("capacidadCarga", "1000").param("identificadorGps", "gps con espacios<>"))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("camionForm", "identificadorGps"));
        assertThat(API.requests).noneMatch(r -> r.method().equals("POST"));
    }

    @Test void regeneratingTheKeyShowsItOnceAndOnlyOnce() throws Exception {
        var flashMap = mvc.perform(post("/admin/camiones/cam1/clave-gps").with(as("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/admin/camiones"))
                .andExpect(flash().attributeExists("claveGps"))
                .andReturn().getFlashMap();
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("POST");
            assertThat(r.path()).isEqualTo("/camiones/cam1/dispositivo-gps/clave");
        });

        // La página siguiente la muestra...
        mvc.perform(get("/admin/camiones").with(as("ADMIN")).flashAttrs(flashMap)).andExpect(status().isOk())
                .andExpect(content().string(containsString("clave-regenerada-123")))
                // Sin depender del salto de línea del template (git lo deja en LF o CRLF según la configuración).
                .andExpect(content().string(org.hamcrest.Matchers.matchesPattern("(?s).*no se\\s+vuelve a mostrar.*")));
        // ...y la que sigue, ya no.
        mvc.perform(get("/admin/camiones").with(as("ADMIN")))
                .andExpect(content().string(not(containsString("clave-regenerada-123"))));
        assertThat(((Map<?, ?>) flashMap.get("claveGps")).get("patente")).isEqualTo("AA123BB");
    }

    @Test void onlyAdministratorsRegenerateKeysAndAlwaysWithCsrf() throws Exception {
        mvc.perform(post("/admin/camiones/cam1/clave-gps").with(as("DONANTE")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/camiones/cam1/clave-gps").with(as("ADMIN"))).andExpect(status().isForbidden());
        assertThat(API.requests).noneMatch(r -> r.path().endsWith("/clave"));
    }

    @Test void aFailedRegenerationShowsTheErrorWithoutInternals() throws Exception {
        API.unavailable = true;
        mvc.perform(post("/admin/camiones/cam1/clave-gps").with(as("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/admin/camiones"))
                .andExpect(flash().attributeExists("error"))
                .andExpect(flash().attribute("error", not(containsString("must-not-be-rendered"))));
    }
}
