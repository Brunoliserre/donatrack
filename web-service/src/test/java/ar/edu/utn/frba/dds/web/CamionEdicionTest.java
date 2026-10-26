package ar.edu.utn.frba.dds.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** Editar un camión desde el administrador: datos precargados, GPS que se conserva o se reemplaza. */
@SpringBootTest
@AutoConfigureMockMvc
class CamionEdicionTest {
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

    private MockHttpServletRequestBuilder editar(String patente, String gps) {
        return post("/admin/camiones/cam1/editar").with(as("ADMIN")).with(csrf())
                .param("patente", patente).param("capacidadVolumen", "25").param("altura", "3.2")
                .param("capacidadCarga", "2500").param("identificadorGps", gps);
    }

    @Test void theTruckFormsExplainEachFieldAndRejectAMalformedPlate() throws Exception {
        for (String pagina : new String[] {"/admin/camiones", "/admin/camiones/cam1/editar"}) {
            mvc.perform(get(pagina).with(as("ADMIN"))).andExpect(status().isOk())
                    .andExpect(content().string(containsString("id=\"patente-ayuda\"")))
                    .andExpect(content().string(containsString("Capacidad de carga, en kg")))
                    .andExpect(content().string(containsString("Los campos con <span class=\"req\">*</span> son")));
        }
        mvc.perform(editar("AB 12", "GPS-AA")).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("camionForm", "patente"))
                .andExpect(content().string(containsString("Ingresá una patente de 6 o 7 letras y números")));
        // Con espacios o guiones es la misma patente: se acepta y se guarda normalizada.
        mvc.perform(editar("ae 111-aa", "GPS-AA")).andExpect(redirectedUrl("/admin/camiones"));
        assertThat(API.requests).anyMatch(r -> r.method().equals("PUT") && r.body().contains("\"patente\":\"AE111AA\""));
    }

    @Test void theListLinksToEditEachTruck() throws Exception {
        mvc.perform(get("/admin/camiones").with(as("ADMIN")))
                .andExpect(content().string(containsString("/admin/camiones/cam1/editar")));
    }

    @Test void theFormComesWithTheCurrentData() throws Exception {
        mvc.perform(get("/admin/camiones/cam1/editar").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Editar camión AA123BB")))
                .andExpect(content().string(containsString("value=\"GPS-AA\"")))
                .andExpect(content().string(containsString("value=\"2000.0\"")))
                .andExpect(content().string(containsString("action=\"/admin/camiones/cam1/editar\"")));
    }

    @Test void keepingTheGpsSavesWithoutShowingAKey() throws Exception {
        mvc.perform(editar("AA123BB", "GPS-AA"))
                .andExpect(redirectedUrl("/admin/camiones"))
                .andExpect(flash().attribute("exito", "Camión actualizado."))
                .andExpect(flash().attributeCount(1));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("PUT");
            assertThat(r.path()).isEqualTo("/camiones/cam1");
            assertThat(r.body()).contains("\"capacidadCarga\":2500.0", "\"identificador\":\"GPS-AA\"");
        });
    }

    @Test void replacingTheGpsShowsTheNewKeyOnce() throws Exception {
        var flashMap = mvc.perform(editar("AA123BB", "GPS-NUEVO"))
                .andExpect(redirectedUrl("/admin/camiones"))
                .andExpect(flash().attributeExists("claveGps"))
                .andReturn().getFlashMap();
        var clave = (Map<?, ?>) flashMap.get("claveGps");
        assertThat(clave.get("clave")).isEqualTo("clave-reemplazo-456");
        assertThat(clave.get("identificador")).isEqualTo("GPS-NUEVO");
    }

    @Test void clearingTheGpsSendsNoDevice() throws Exception {
        mvc.perform(editar("AA123BB", "")).andExpect(redirectedUrl("/admin/camiones"));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("PUT");
            assertThat(r.body()).doesNotContain("dispositivoGPS");
        });
    }

    @Test void anotherTrucksPlateOrGpsIsRejectedOnTheField() throws Exception {
        mvc.perform(editar("AC456DE", "GPS-AA")).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("camionForm", "patente"));
        mvc.perform(post("/admin/camiones").with(as("ADMIN")).with(csrf())
                .param("patente", "AE111AA").param("capacidadVolumen", "20").param("altura", "3")
                .param("capacidadCarga", "1000").param("identificadorGps", "GPS-AA"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("camionForm", "identificadorGps"))
                .andExpect(content().string(containsString("Ese GPS ya está asignado al camión AA123BB")));
        assertThat(API.requests).noneMatch(r -> r.method().equals("PUT") || r.method().equals("POST"));
    }

    @Test void invalidDataStaysOnTheEditPage() throws Exception {
        mvc.perform(editar("", "GPS-AA")).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("camionForm", "patente"))
                .andExpect(content().string(containsString("Guardar cambios")));
        assertThat(API.requests).noneMatch(r -> r.method().equals("PUT"));
    }

    @Test void aRejectedUpdateShowsTheErrorWithoutInternals() throws Exception {
        API.unavailable = true;
        mvc.perform(editar("AA123BB", "GPS-AA")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Guardar cambios")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("must-not-be-rendered"))));
    }

    @Test void aMissingTruckGoesBackToTheList() throws Exception {
        API.unavailable = true;
        mvc.perform(get("/admin/camiones/cam1/editar").with(as("ADMIN")))
                .andExpect(redirectedUrl("/admin/camiones"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test void onlyAdministratorsEditAndAlwaysWithCsrf() throws Exception {
        mvc.perform(get("/admin/camiones/cam1/editar").with(as("DONANTE"))).andExpect(status().isForbidden());
        mvc.perform(post("/admin/camiones/cam1/editar").with(as("ADMIN"))
                .param("patente", "AA123BB")).andExpect(status().isForbidden());
        assertThat(API.requests).noneMatch(r -> r.method().equals("PUT"));
    }
}
