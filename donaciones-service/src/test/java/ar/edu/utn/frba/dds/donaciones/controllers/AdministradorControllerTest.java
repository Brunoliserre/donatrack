package ar.edu.utn.frba.dds.donaciones.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.dds.donaciones.dto.EstadoImportJob;
import ar.edu.utn.frba.dds.donaciones.dto.ImportJobResponse;
import ar.edu.utn.frba.dds.donaciones.services.AdministradorService;
import ar.edu.utn.frba.dds.donaciones.services.ImportJobService;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class AdministradorControllerTest {

    private static final UUID JOB_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private ImportJobService importJobService;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        AdministradorService administradorService = mock(AdministradorService.class);
        importJobService = mock(ImportJobService.class);
        mvc = MockMvcBuilders.standaloneSetup(
                new AdministradorController(administradorService, importJobService)).build();
    }

    @Test
    @DisplayName("el alta multipart responde 202 con la ubicacion del job")
    void altaMultipartResponde202() throws Exception {
        when(importJobService.iniciar(eq(1L), any(byte[].class), eq("donantes.csv")))
                .thenReturn(new ImportJobResponse(JOB_ID, EstadoImportJob.EN_COLA,
                        "donantes.csv", 2, 0, null, null));

        mvc.perform(multipart("/administradores/1/importar-donantes")
                .file(new MockMultipartFile("archivo", "donantes.csv", "text/csv",
                        "TipoPersona,DNI,12345678,Ana,ana@mail.com,\n"
                                .getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Location",
                        "/administradores/1/importar-donantes/" + JOB_ID))
                .andExpect(jsonPath("$.estado").value("EN_COLA"))
                .andExpect(jsonPath("$.totalFilas").value(2));
    }

    @Test
    @DisplayName("rechaza un archivo faltante o que no sea CSV")
    void rechazaArchivoInvalido() throws Exception {
        mvc.perform(multipart("/administradores/1/importar-donantes"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/administradores/1/importar-donantes")
                .file(new MockMultipartFile("archivo", "datos.txt", "text/plain", "x".getBytes())))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("consulta el estado de un job propio y oculta los ajenos")
    void consultaEstadoDelJob() throws Exception {
        ImportJobResponse job = new ImportJobResponse(JOB_ID, EstadoImportJob.COMPLETADA,
                "donantes.csv", 2, 2, null, null);
        when(importJobService.estado(JOB_ID, 1L)).thenReturn(Optional.of(job));
        when(importJobService.estado(JOB_ID, 2L)).thenReturn(Optional.empty());

        mvc.perform(get("/administradores/1/importar-donantes/" + JOB_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("COMPLETADA"));
        mvc.perform(get("/administradores/2/importar-donantes/" + JOB_ID))
                .andExpect(status().isNotFound());
    }
}
