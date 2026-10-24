package ar.edu.utn.frba.dds.donaciones.controllers;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.dds.donaciones.config.AccesoPropio;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.MatchmakingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Una transición de estado que el dominio no admite es un conflicto (409 con el motivo), no un error del servidor. */
class TransicionInvalidaHttpTest {

    private DonacionService donaciones;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        donaciones = mock(DonacionService.class);
        mvc = MockMvcBuilders.standaloneSetup(new DonacionController(donaciones, mock(MatchmakingService.class),
                        mock(AccesoPropio.class)))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    @DisplayName("marcar lista para entregar una donación en depósito responde 409 con el motivo del dominio")
    void listaParaEntregarDesdeDeposito() throws Exception {
        when(donaciones.marcarListaParaEntregar(7L))
                .thenThrow(new IllegalStateException("No se puede marcar como lista para entregar desde depósito"));

        mvc.perform(post("/donaciones/7/lista-para-entregar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("No se puede marcar como lista para entregar desde depósito"));
    }

    @Test
    @DisplayName("una donación inexistente sigue siendo 404")
    void donacionInexistente() throws Exception {
        when(donaciones.marcarListaParaEntregar(99L)).thenThrow(new IllegalArgumentException("Donacion no encontrada"));

        mvc.perform(post("/donaciones/99/lista-para-entregar")).andExpect(status().isNotFound());
    }
}
