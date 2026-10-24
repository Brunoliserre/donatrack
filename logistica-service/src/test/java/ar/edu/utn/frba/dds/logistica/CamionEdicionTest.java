package ar.edu.utn.frba.dds.logistica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.controllers.CamionController;
import ar.edu.utn.frba.dds.logistica.dto.CamionRequestDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.DispositivoGPS;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.services.CamionService;
import ar.edu.utn.frba.dds.logistica.services.ChoferService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Editar un camión: patente y GPS no se repiten entre camiones, y un GPS nuevo recibe su clave en la respuesta. */
@DisplayName("Edición de camiones")
class CamionEdicionTest {

    private static final String CLAVE = "clave-del-gps-1";

    private CamionRepository camiones;
    private CamionService servicio;
    private CamionController controlador;
    private Camion camion;

    private static DispositivoGPS gps(String identificador) {
        DispositivoGPS dispositivo = new DispositivoGPS();
        dispositivo.setIdentificador(identificador);
        dispositivo.setActivo(true);
        dispositivo.setFrecuenciaReporteSegundos(30);
        return dispositivo;
    }

    private static Camion camion(String id, String patente, String identificadorGps) {
        Camion camion = new Camion();
        camion.setId(id);
        camion.setPatente(patente);
        camion.setCapacidadVolumen(10.0);
        camion.setAltura(2.5);
        camion.setCapacidadCarga(1000.0);
        if (identificadorGps != null) camion.setDispositivoGPS(gps(identificadorGps));
        return camion;
    }

    private static CamionRequestDTO pedido(String patente, String identificadorGps) {
        CamionRequestDTO pedido = new CamionRequestDTO();
        pedido.setPatente(patente);
        pedido.setCapacidadVolumen(12.0);
        pedido.setAltura(3.0);
        pedido.setCapacidadCarga(1500.0);
        if (identificadorGps != null) pedido.setDispositivoGPS(gps(identificadorGps));
        return pedido;
    }

    @BeforeEach
    void preparar() {
        camiones = mock(CamionRepository.class);
        servicio = new CamionService(camiones);
        controlador = new CamionController(servicio, mock(ChoferService.class));

        camion = camion("c1", "AB123CD", "GPS-1");
        camion.getDispositivoGPS().asignarClave(CLAVE);
        Camion otro = camion("c2", "AC456DE", "GPS-2");
        when(camiones.findById("c1")).thenReturn(Optional.of(camion));
        when(camiones.findByPatente("AB123CD")).thenReturn(Optional.of(camion));
        when(camiones.findByPatente("AC456DE")).thenReturn(Optional.of(otro));
        when(camiones.findByDispositivoGPS_Identificador("GPS-1")).thenReturn(Optional.of(camion));
        when(camiones.findByDispositivoGPS_Identificador("GPS-2")).thenReturn(Optional.of(otro));
        when(camiones.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
    }

    @Test
    @DisplayName("con la misma patente y el mismo GPS, se guardan los datos nuevos y la clave sigue valiendo")
    void editarConservandoPatenteYGps() {
        var respuesta = controlador.actualizar("c1", pedido("AB123CD", "GPS-1"));

        assertEquals(1500.0, camion.getCapacidadCarga());
        assertNull(respuesta.claveDispositivo(), "no se generó una clave nueva");
        assertTrue(camion.getDispositivoGPS().claveValida(CLAVE));
    }

    @Test
    @DisplayName("al cambiar el GPS se genera una clave nueva, viene en la respuesta y la anterior deja de valer")
    void cambiarGpsGeneraClave() {
        var respuesta = controlador.actualizar("c1", pedido("AB123CD", "GPS-REEMPLAZO"));

        assertNotNull(respuesta.claveDispositivo());
        assertEquals("GPS-REEMPLAZO", respuesta.identificadorGps());
        assertTrue(camion.getDispositivoGPS().claveValida(respuesta.claveDispositivo()));
        assertTrue(!camion.getDispositivoGPS().claveValida(CLAVE));
    }

    @Test
    @DisplayName("sacarle el GPS deja el camión sin dispositivo")
    void quitarGps() {
        var respuesta = controlador.actualizar("c1", pedido("AB123CD", null));

        assertNull(camion.getDispositivoGPS());
        assertNull(respuesta.identificadorGps());
        assertNull(respuesta.claveDispositivo());
    }

    @Test
    @DisplayName("no se puede usar la patente ni el GPS de otro camión, y no se guarda nada")
    void patenteOGpsDeOtroCamion() {
        var patente = assertThrows(IllegalArgumentException.class,
                () -> servicio.actualizar("c1", camion(null, "AC456DE", "GPS-1")));
        var dispositivo = assertThrows(IllegalArgumentException.class,
                () -> servicio.actualizar("c1", camion(null, "AB123CD", "GPS-2")));

        assertTrue(patente.getMessage().contains("AC456DE"));
        assertTrue(dispositivo.getMessage().contains("GPS-2"), dispositivo.getMessage());
        verify(camiones, never()).save(any());
    }

    @Test
    @DisplayName("al dar de alta tampoco se puede repetir el GPS de otro camión")
    void altaConGpsRepetido() {
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(camion(null, "AD789EF", "GPS-2")));
        verify(camiones, never()).save(any());
    }

    @Test
    @DisplayName("la edición valida el GPS igual que el alta")
    void gpsInvalidoAlEditar() {
        Camion sinIdentificador = camion(null, "AB123CD", " ");

        assertThrows(IllegalArgumentException.class, () -> servicio.actualizar("c1", sinIdentificador));
        verify(camiones, never()).save(any());
    }
}
