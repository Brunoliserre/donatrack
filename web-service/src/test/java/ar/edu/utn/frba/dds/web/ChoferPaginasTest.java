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

/** El chofer ve las rutas de su camión y las inicia; la administración da de alta choferes y ve las rutas. */
@SpringBootTest
@AutoConfigureMockMvc
class ChoferPaginasTest {
    private static final ApiFixture API = new ApiFixture();
    @Autowired MockMvc mvc;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    ar.edu.utn.frba.dds.web.security.AccessTokenProvider tokens;

    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("web.apis.donaciones", API::url);
        registry.add("web.apis.incentivos", API::url);
        registry.add("web.apis.logistica", API::url);
        registry.add("web.apis.auth", API::url);
    }

    @AfterAll static void stop() { API.close(); }

    @BeforeEach void reset() {
        API.unavailable = false; API.empty = false; API.rutaPlanificada = true; API.choferSinCamion = false;
        API.rutaTerminada = false; API.planificadorCaido = false;
        API.requests.clear();
        org.mockito.Mockito.when(tokens.accessToken()).thenReturn(java.util.Optional.empty());
    }

    private RequestPostProcessor as(String role) {
        return oidcLogin().idToken(token -> token.subject("test").claim("name", "Usuario de prueba")
                .claim("role", role).claim("business_id", 7L))
                .authorities(AuthorityUtils.createAuthorityList("ROLE_" + role));
    }

    // ---- la aplicación del chofer

    @Test void theDriverSeesTheCurrentRoutesOfItsTruckAndTheNextStop() throws Exception {
        mvc.perform(get("/chofer/rutas").with(as("CHOFER"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("AA123BB")))
                .andExpect(content().string(containsString("Comedor Norte")))
                .andExpect(content().string(containsString("Av. Rivadavia 5000")))
                .andExpect(content().string(containsString("Iniciada el 20/10 08:15")))
                .andExpect(content().string(containsString("Próximo destino")))
                .andExpect(content().string(not(containsString("/chofer/rutas/ruta1/iniciar"))))
                .andExpect(content().string(not(containsString("01/10/2026"))))   // la finalizada no se muestra
                .andExpect(content().string(containsString("Mis rutas")));
    }

    @Test void withARouteInProgressThePlannedOnesWait() throws Exception {
        mvc.perform(get("/chofer/rutas").with(as("CHOFER"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Terminá la ruta en curso para iniciar esta.")))
                .andExpect(content().string(not(containsString("/chofer/rutas/ruta2/iniciar"))));
    }

    @Test void whenTheRouteFinishesItDisappearsAndTheNextOneCanStart() throws Exception {
        API.rutaTerminada = true;
        mvc.perform(get("/chofer/rutas").with(as("CHOFER"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("/chofer/rutas/ruta2/iniciar")))
                .andExpect(content().string(not(containsString("Iniciada el 20/10 08:15"))))
                .andExpect(content().string(not(containsString("Terminá la ruta en curso"))));
        mvc.perform(get("/admin/rutas").with(as("ADMIN")))
                .andExpect(content().string(containsString("Terminó 20/10 13:40")));
    }

    @Test void startingARouteCallsLogisticsAndConfirms() throws Exception {
        mvc.perform(post("/chofer/rutas/ruta2/iniciar").with(as("CHOFER")).with(csrf()))
                .andExpect(redirectedUrl("/chofer/rutas"))
                .andExpect(flash().attribute("exito", containsString("En traslado")));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("POST");
            assertThat(r.path()).isEqualTo("/rutas/ruta2/iniciar");
            assertThat(r.body()).doesNotContain("identificadorChofer");   // quién inicia sale del token
        });
    }

    @Test void aRejectedStartShowsTheErrorWithoutInternals() throws Exception {
        API.unavailable = true;
        mvc.perform(post("/chofer/rutas/ruta2/iniciar").with(as("CHOFER")).with(csrf()))
                .andExpect(redirectedUrl("/chofer/rutas"))
                .andExpect(flash().attribute("error", not(containsString("must-not-be-rendered"))));
    }

    @Test void aDriverWithoutTruckIsToldWhatToDo() throws Exception {
        API.choferSinCamion = true; API.rutaPlanificada = false;
        mvc.perform(get("/chofer/rutas").with(as("CHOFER"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Todavía no tenés un camión asignado")));
    }

    @Test void onlyDriversUseTheDriverAppAndAlwaysWithCsrf() throws Exception {
        mvc.perform(get("/chofer/rutas").with(as("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/chofer/rutas").with(as("ENTIDAD"))).andExpect(status().isForbidden());
        mvc.perform(post("/chofer/rutas/ruta2/iniciar").with(as("CHOFER"))).andExpect(status().isForbidden());
        mvc.perform(get("/admin/choferes").with(as("CHOFER"))).andExpect(status().isForbidden());
        assertThat(API.requests).noneMatch(r -> r.path().endsWith("/iniciar"));
    }

    @Test void driverCanReportFailedDeliveryWithReasonFromMyRoutes() throws Exception {
        mvc.perform(get("/chofer/rutas").with(as("CHOFER"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("/chofer/rutas/ruta1/entregas/ent1/no-recibida")))
                .andExpect(content().string(containsString("Reportar entrega fallida")));

        mvc.perform(post("/chofer/rutas/ruta1/entregas/ent1/no-recibida").with(as("CHOFER")).with(csrf())
                .param("motivo", ""))
                .andExpect(redirectedUrl("/chofer/rutas"))
                .andExpect(flash().attributeExists("error"));
        assertThat(API.requests).noneMatch(r -> r.path().endsWith("/no-recibida"));

        mvc.perform(post("/chofer/rutas/ruta1/entregas/ent1/no-recibida").with(as("CHOFER")).with(csrf())
                .param("motivo", "Domicilio cerrado"))
                .andExpect(redirectedUrl("/chofer/rutas"))
                .andExpect(flash().attribute("exito", containsString("fallida")));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("POST");
            assertThat(r.path()).isEqualTo("/rutas/ruta1/entregas/ent1/no-recibida");
            assertThat(r.body()).contains("Domicilio cerrado");
        });
    }

    // ---- administración

    @Test void theAdminListsDriversWithTheirTruck() throws Exception {
        mvc.perform(get("/admin/choferes").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Chofer")))
                .andExpect(content().string(containsString("ana@flota.com")))
                .andExpect(content().string(containsString("<option value=\"cam1\" selected=\"selected\">AA123BB</option>")))
                .andExpect(content().string(not(containsString("clave-gps-valor"))));
    }

    @Test void theNewDriverFormMarksTheRequiredFieldsAndExplainsThem() throws Exception {
        mvc.perform(get("/admin/choferes").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("<details class=\"alta-plegable\">")))
                .andExpect(content().string(containsString("aria-describedby=\"email-ayuda email-error\"")))
                .andExpect(content().string(containsString("Camión (opcional)")));
    }

    @Test void creatingADriverShowsTheTemporaryPasswordOnce() throws Exception {
        var flashMap = mvc.perform(post("/admin/choferes").with(as("ADMIN")).with(csrf())
                        .param("nombre", "Nuevo Chofer").param("email", "nuevo@flota.com").param("camionId", "cam2"))
                .andExpect(redirectedUrl("/admin/choferes"))
                .andExpect(flash().attributeExists("cuentaChofer"))
                .andReturn().getFlashMap();
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.path()).isEqualTo("/api/choferes");
            assertThat(r.body()).contains("\"nombre\":\"Nuevo Chofer\"", "\"email\":\"nuevo@flota.com\"", "\"camionId\":\"cam2\"");
        });
        assertThat(((Map<?, ?>) flashMap.get("cuentaChofer")).get("password")).isEqualTo("Temporal-12345");

        mvc.perform(get("/admin/choferes").with(as("ADMIN")).flashAttrs(flashMap))
                .andExpect(content().string(containsString("Temporal-12345")));
        mvc.perform(get("/admin/choferes").with(as("ADMIN")))
                .andExpect(content().string(not(containsString("Temporal-12345"))));
    }

    @Test void invalidDriverDataIsRejectedWithoutCreatingAnAccount() throws Exception {
        mvc.perform(post("/admin/choferes").with(as("ADMIN")).with(csrf())
                        .param("nombre", " ").param("email", "no-es-un-correo"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("choferForm", "nombre", "email"));
        assertThat(API.requests).noneMatch(r -> r.path().equals("/api/choferes"));
    }

    @Test void theAdminChangesTheDriversTruck() throws Exception {
        mvc.perform(post("/admin/choferes/7/camion").with(as("ADMIN")).with(csrf()).param("camionId", "cam2"))
                .andExpect(redirectedUrl("/admin/choferes"));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("PUT");
            assertThat(r.path()).isEqualTo("/choferes/7/camion");
            assertThat(r.body()).contains("\"camionId\":\"cam2\"");
        });
    }

    @Test void planNowAsksLogisticsAndExplainsTheResult() throws Exception {
        mvc.perform(get("/admin/rutas").with(as("ADMIN")))
                .andExpect(content().string(containsString("Se conserva el botón para entorno de desarrollo.")));
        mvc.perform(post("/admin/rutas/planificar").with(as("ADMIN")).with(csrf()))
                .andExpect(redirectedUrl("/admin/rutas"))
                .andExpect(flash().attribute("exito", containsString("2 donaciones con 1 camiones")))
                .andExpect(flash().attribute("error", containsString("1 donación no se planificó porque su entidad no tiene ubicación")));
        assertThat(API.requests).anySatisfy(r -> {
            assertThat(r.method()).isEqualTo("POST");
            assertThat(r.path()).isEqualTo("/planificaciones/ahora");
        });

        API.planificadorCaido = true;
        mvc.perform(post("/admin/rutas/planificar").with(as("ADMIN")).with(csrf()))
                .andExpect(flash().attribute("error", containsString("planificador externo no respondió")));
        mvc.perform(post("/admin/rutas/planificar").with(as("CHOFER")).with(csrf())).andExpect(status().isForbidden());
    }

    @Test void theAdminSeesEveryRouteWithTruckAndWhoStartedIt() throws Exception {
        mvc.perform(get("/admin/rutas").with(as("ADMIN"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("PLANIFICADA")))
                .andExpect(content().string(containsString("FINALIZADA")))
                .andExpect(content().string(containsString("Ana Chofer")))
                .andExpect(content().string(containsString("Inició 20/10 08:15")))
                .andExpect(content().string(containsString("AA123BB")));
    }
}
