package ar.edu.utn.frba.dds.logistica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.dto.ReporteGpsRequestDTO;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.dispositivos.DispositivoGPS;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.CamionService;
import ar.edu.utn.frba.dds.logistica.services.GpsService;
import ar.edu.utn.frba.dds.logistica.validaciones.DispositivoNoAutorizadoException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Cada GPS se autentica con la clave de su dispositivo; solo puede reportar posiciones de rutas de su camión. */
@DisplayName("Autenticación de los dispositivos GPS")
class GpsAutenticacionTest {

    private static final String CLAVE = "clave-del-gps-1";

    private CamionRepository camiones;
    private RutaRepository rutas;
    private GpsService gps;
    private Camion camion;
    private RutaReparto ruta;

    private static Camion camion(String id, String patente, String identificadorGps) {
        Camion camion = new Camion();
        camion.setId(id);
        camion.setPatente(patente);
        camion.setCapacidadVolumen(10.0);
        camion.setAltura(2.5);
        camion.setCapacidadCarga(1000.0);
        if (identificadorGps != null) {
            DispositivoGPS dispositivo = new DispositivoGPS();
            dispositivo.setIdentificador(identificadorGps);
            dispositivo.setActivo(true);
            dispositivo.setFrecuenciaReporteSegundos(5);
            camion.setDispositivoGPS(dispositivo);
        }
        return camion;
    }

    private static RutaReparto ruta(String id, String camionId) {
        RutaReparto ruta = new RutaReparto();
        ruta.setId(id);
        ruta.setCamionId(camionId);
        ruta.setEstado(EstadoRuta.INICIADA);
        return ruta;
    }

    private static ReporteGpsRequestDTO reporte(String rutaId, String dispositivo) {
        ReporteGpsRequestDTO reporte = new ReporteGpsRequestDTO();
        reporte.setRutaId(rutaId);
        reporte.setIdentificadorDispositivo(dispositivo);
        reporte.setLatitud(-34.6);
        reporte.setLongitud(-58.4);
        reporte.setVelocidadKmH(30.0);
        reporte.setFechaHora(LocalDateTime.now());
        return reporte;
    }

    @BeforeEach
    void preparar() {
        camiones = mock(CamionRepository.class);
        rutas = mock(RutaRepository.class);
        gps = new GpsService(rutas, camiones);

        camion = camion("c1", "AB123CD", "GPS-1");
        camion.getDispositivoGPS().asignarClave(CLAVE);
        ruta = ruta("r1", "c1");
        when(camiones.findByDispositivoGPS_Identificador("GPS-1")).thenReturn(Optional.of(camion));
        when(camiones.findById("c1")).thenReturn(Optional.of(camion));
        when(rutas.findById("r1")).thenReturn(Optional.of(ruta));
        when(rutas.findAll()).thenReturn(List.of(ruta));
    }

    // ---- autenticación
    @Test
    @DisplayName("con la clave correcta, el reporte se registra en la ruta de su camión")
    void claveCorrecta() {
        gps.registrarReporte(reporte("r1", "GPS-1"), CLAVE);

        verify(rutas).save(ruta);
        assertEquals("GPS-1", ruta.getSeguimientoRuta().obtenerUbicacionActual().getIdentificadorDispositivo());
    }

    @Test
    @DisplayName("sin rutaId, se usa la ruta iniciada del camión autenticado")
    void sinRutaUsaLaDelCamion() {
        RutaReparto deOtro = ruta("r9", "c9");
        when(rutas.findAll()).thenReturn(List.of(deOtro, ruta));

        gps.registrarReporte(reporte(null, "GPS-1"), CLAVE);

        verify(rutas).save(ruta);
        verify(rutas, never()).save(deOtro);
    }

    @Test
    @DisplayName("clave equivocada, sin clave o dispositivo desconocido: 401 con el mismo mensaje y sin guardar nada")
    void rechazos() {
        var equivocada = assertThrows(DispositivoNoAutorizadoException.class,
                () -> gps.registrarReporte(reporte("r1", "GPS-1"), "otra-clave"));
        var sinClave = assertThrows(DispositivoNoAutorizadoException.class,
                () -> gps.registrarReporte(reporte("r1", "GPS-1"), null));
        var desconocido = assertThrows(DispositivoNoAutorizadoException.class,
                () -> gps.registrarReporte(reporte("r1", "GPS-NO-EXISTE"), CLAVE));

        assertEquals(equivocada.getMessage(), desconocido.getMessage(), "no revela si el dispositivo existe");
        assertEquals(equivocada.getMessage(), sinClave.getMessage());
        verify(rutas, never()).save(any());
    }

    @Test
    @DisplayName("un dispositivo sin clave generada no puede reportar")
    void dispositivoSinClave() {
        Camion sinClave = camion("c2", "AC456DE", "GPS-2");
        when(camiones.findByDispositivoGPS_Identificador("GPS-2")).thenReturn(Optional.of(sinClave));

        assertThrows(DispositivoNoAutorizadoException.class, () -> gps.registrarReporte(reporte("r1", "GPS-2"), ""));
    }

    @Test
    @DisplayName("un GPS autenticado no puede reportar en la ruta de otro camión ni en una ruta sin camión")
    void soloRutasDeSuCamion() {
        RutaReparto deOtro = ruta("r2", "c2");
        RutaReparto sinCamion = ruta("r3", null);
        when(rutas.findById("r2")).thenReturn(Optional.of(deOtro));
        when(rutas.findById("r3")).thenReturn(Optional.of(sinCamion));

        assertThrows(IllegalArgumentException.class, () -> gps.registrarReporte(reporte("r2", "GPS-1"), CLAVE));
        assertThrows(IllegalArgumentException.class, () -> gps.registrarReporte(reporte("r3", "GPS-1"), CLAVE));
        verify(rutas, never()).save(any());
    }

    // ---- la clave del dispositivo
    @Test
    @DisplayName("se guarda solo el hash, y el hash no entra ni sale por JSON")
    void soloHashYFueraDelJson() throws Exception {
        // Como el de Spring: los campos desconocidos se ignoran (claveHash no es una propiedad del JSON).
        ObjectMapper json = new ObjectMapper()
                .disable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        String salida = json.writeValueAsString(camion.getDispositivoGPS());
        assertFalse(salida.contains("claveHash"), salida);
        assertFalse(salida.contains(CLAVE));

        DispositivoGPS entrante = json.readValue(
                "{\"identificador\":\"GPS-1\",\"activo\":true,\"claveHash\":\"hash-inventado\"}", DispositivoGPS.class);
        assertFalse(entrante.tieneClave(), "no se puede fijar la clave desde afuera");
    }

    @Test
    @DisplayName("generar una clave nueva invalida la anterior; sin GPS no se puede generar")
    void generarClave() {
        CamionService servicio = new CamionService(camiones);
        String primera = servicio.generarClaveGps("c1");
        String segunda = servicio.generarClaveGps("c1");

        assertNotEquals(primera, segunda);
        assertTrue(primera.length() >= 40, "32 bytes aleatorios");
        assertFalse(camion.getDispositivoGPS().claveValida(primera));
        assertTrue(camion.getDispositivoGPS().claveValida(segunda));

        Camion sinGps = camion("c3", "AD789EF", null);
        when(camiones.findById("c3")).thenReturn(Optional.of(sinGps));
        assertThrows(IllegalArgumentException.class, () -> servicio.generarClaveGps("c3"));
    }

    @Test
    @DisplayName("al actualizar el camión, el mismo GPS conserva su clave; uno distinto necesita una nueva")
    void actualizarConservaLaClave() {
        CamionService servicio = new CamionService(camiones);
        when(camiones.save(any())).thenAnswer(llamada -> llamada.getArgument(0));

        servicio.actualizar("c1", camion("c1", "AB123CD", "GPS-1"));
        assertTrue(camion.getDispositivoGPS().claveValida(CLAVE));

        servicio.actualizar("c1", camion("c1", "AB123CD", "GPS-NUEVO"));
        assertFalse(camion.getDispositivoGPS().tieneClave());
    }
}
