package ar.edu.utn.frba.dds.donaciones.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.donaciones.dto.EstadoImportJob;
import ar.edu.utn.frba.dds.donaciones.dto.ImportJobResponse;
import ar.edu.utn.frba.dds.donaciones.dto.ImportacionDonantesResponse;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.IntConsumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ImportJobServiceTest {

    private static final byte[] CSV = ("TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
            + "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n"
            + "HUMANA,DNI,87654321,Beto Gomez,beto@mail.com,\n")
            .getBytes(StandardCharsets.UTF_8);

    private ExecutorService executor;
    private AdministradorService administradorService;
    private ImportJobService importJobService;

    @BeforeEach
    void setUp() {
        executor = Executors.newSingleThreadExecutor();
        administradorService = mock(AdministradorService.class);
        when(administradorService.importarDonantes(any(InputStream.class), anyString(),
                any(IntConsumer.class))).thenReturn(new ImportacionDonantesResponse(0, 0, 0, 0, List.of()));
        importJobService = new ImportJobService(administradorService, executor);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    @DisplayName("ejecuta la importacion en segundo plano y publica el resultado")
    void ejecutaImportacionEnSegundoPlano() throws Exception {
        when(administradorService.importarDonantes(any(InputStream.class), anyString(),
                any(IntConsumer.class))).thenAnswer(invocacion -> {
                    IntConsumer progreso = invocacion.getArgument(2);
                    progreso.accept(1);
                    progreso.accept(2);
                    return new ImportacionDonantesResponse(2, 1, 1, 0, List.of());
                });

        ImportJobResponse iniciado = importJobService.iniciar(7, CSV, "donantes.csv");
        ImportJobResponse terminado = esperar(iniciado.id(), 7);

        assertEquals(EstadoImportJob.COMPLETADA, terminado.estado());
        assertEquals(2, terminado.totalFilas());
        assertEquals(2, terminado.filasLeidas());
        assertEquals(1, terminado.resultado().creados());
        assertEquals(1, terminado.resultado().actualizados());
        assertNull(terminado.error());
        assertTrue(importJobService.estado(iniciado.id(), 8).isEmpty());
    }

    @Test
    @DisplayName("marca el job como fallido y no expone el detalle tecnico")
    void marcaJobFallido() throws Exception {
        when(administradorService.importarDonantes(any(InputStream.class), anyString(),
                any(IntConsumer.class))).thenThrow(
                new IllegalStateException("Error al leer el archivo CSV: donantes.csv"));

        ImportJobResponse iniciado = importJobService.iniciar(7, CSV, "donantes.csv");
        ImportJobResponse terminado = esperar(iniciado.id(), 7);

        assertEquals(EstadoImportJob.FALLIDA, terminado.estado());
        assertEquals("No se pudo leer el archivo CSV. Verificá que esté codificado en UTF-8.",
                terminado.error());
        assertNull(terminado.resultado());
    }

    @Test
    @DisplayName("rechaza un archivo vacio")
    void rechazaArchivoVacio() {
        assertThrows(IllegalArgumentException.class,
                () -> importJobService.iniciar(7, new byte[0], "donantes.csv"));
    }

    @Test
    @DisplayName("no cuenta la cabecera como fila a procesar")
    void noCuentaLaCabecera() {
        ImportJobResponse iniciado = importJobService.iniciar(7, CSV, "donantes.csv");
        assertEquals(2, iniciado.totalFilas());
        assertEquals(EstadoImportJob.EN_COLA, iniciado.estado());
    }

    @Test
    @DisplayName("ignora lineas vacias y el BOM al contar filas")
    void noCuentaLineasVaciasNiBom() {
        byte[] contenido = ("\uFEFF\nTipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n")
                .getBytes(StandardCharsets.UTF_8);
        ImportJobResponse iniciado = importJobService.iniciar(7, contenido, "donantes.csv");
        assertEquals(1, iniciado.totalFilas());
    }

    private ImportJobResponse esperar(UUID id, long adminId) throws InterruptedException {
        for (int intento = 0; intento < 200; intento++) {
            ImportJobResponse estado = importJobService.estado(id, adminId).orElseThrow();
            if (estado.estado() == EstadoImportJob.COMPLETADA
                    || estado.estado() == EstadoImportJob.FALLIDA) {
                return estado;
            }
            Thread.sleep(10);
        }
        fail("La importación no terminó a tiempo");
        return null;
    }
}
