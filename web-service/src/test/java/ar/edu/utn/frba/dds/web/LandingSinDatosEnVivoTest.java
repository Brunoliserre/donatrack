package ar.edu.utn.frba.dds.web;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Modo offline DESACTIVADO (no eliminado): se conserva esta suite por si vuelve a encenderse la
 * bandera web.landing.datos-en-vivo. Hoy la landing siempre consulta /public/landing, así que la
 * suite queda deshabilitada; los textos "Disponible próximamente" siguen en index.html comentados.
 *
 * Los backends exigen token y la landing es anónima: con la bandera apagada no consulta a nadie
 * y muestra "Disponible próximamente" en lugar de errores o de números que no pudo obtener.
 */
@Disabled("Modo sin datos en vivo desactivado: la landing siempre consulta /public/landing")
@SpringBootTest(properties = "web.landing.datos-en-vivo=false")
@AutoConfigureMockMvc
class LandingSinDatosEnVivoTest {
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
    @BeforeEach void reset() { API.unavailable = false; API.empty = false; API.requests.clear(); }

    @Test void landingDoesNotCallAnyApi() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        assertThat(API.requests).isEmpty();
    }

    @Test void landingShowsComingSoonInsteadOfErrorsOrInventedNumbers() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(model().attribute("datosEnVivo", false))
                .andExpect(model().attribute("totalEntregadas", nullValue()))
                .andExpect(content().string(containsString("Disponible próximamente")))
                .andExpect(content().string(containsString("Muy pronto vas a poder ver")))
                .andExpect(content().string(not(containsString("Sin conexión"))))
                .andExpect(content().string(not(containsString("No se pudo consultar"))))
                .andExpect(content().string(not(containsString("Todavía no hay donaciones entregadas"))));
    }

    @Test void landingKeepsItsSections() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"donaciones-recientes\"")))
                .andExpect(content().string(containsString("id=\"mapa\"")))
                .andExpect(content().string(containsString("id=\"como-funciona\"")));
    }
}
