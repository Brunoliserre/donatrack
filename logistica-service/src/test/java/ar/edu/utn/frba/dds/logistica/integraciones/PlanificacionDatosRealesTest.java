package ar.edu.utn.frba.dds.logistica.integraciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import ar.edu.utn.frba.dds.logistica.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.logistica.dto.planificacion.DonacionLogisticaDTO;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookData;
import ar.edu.utn.frba.dds.logistica.dto.webhook.WebhookStop;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.planificacion.LotePlanificacion;
import ar.edu.utn.frba.dds.logistica.services.PlanificacionService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Lo que se le manda al planificador sale de la donación real (antes eran ceros fijos y el proveedor respondía 400), y
 * el planificador simulado arma rutas que respetan la capacidad de los camiones.
 */
@DisplayName("Planificación con datos reales")
class PlanificacionDatosRealesTest {

    private final DonacionesClient cliente =
            new DonacionesClient("http://127.0.0.1:1", mock(ServiceTokenInterceptor.class));

    private static DonacionesClient.DonacionResponse donacion(long id, Integer cantidad, Double peso, Double volumen,
                                                              boolean conUbicacion) {
        var r = new DonacionesClient.DonacionResponse();
        r.id = id;
        r.cantidad = cantidad;
        r.pesoTotalKg = peso;
        r.volumenTotalM3 = volumen;
        r.entidadDestino = new DonacionesClient.EntidadDestinoResponse();
        r.entidadDestino.id = 3L;
        r.entidadDestino.razonSocial = "Comedor Norte";
        r.entidadDestino.direccion = "Av. Rivadavia 5000, CABA";
        if (conUbicacion) {
            r.entidadDestino.latitud = -34.6183;
            r.entidadDestino.longitud = -58.4364;
        }
        return r;
    }

    // ---- lo que se manda

    @Test
    @DisplayName("la entrega lleva la entidad destino, su dirección, su ubicación y el peso y volumen cargados")
    void datosReales() {
        DonacionLogisticaDTO entrega = cliente.mapearALogisticaDTO(donacion(10, 4, 20.0, 0.4, true));

        assertEquals("10", entrega.getDonacionId());
        assertEquals("3", entrega.getEntidadBeneficiariaId(), "antes ponía el id de la donación");
        assertEquals("Comedor Norte", entrega.getNombreBeneficiaria());
        assertEquals("Av. Rivadavia 5000, CABA", entrega.getDireccionDestino());
        assertEquals(-34.6183, entrega.getLatitudDestino());
        assertEquals(20.0, entrega.getPesoTotalKg());
        assertEquals(0.4, entrega.getVolumenTotalM3());
    }

    @Test
    @DisplayName("sin peso ni volumen cargados se estiman por unidad (siempre mayores a cero)")
    void estimacion() {
        DonacionLogisticaDTO entrega = cliente.mapearALogisticaDTO(donacion(10, 5, null, 0.0, true));

        assertEquals(5.0, entrega.getPesoTotalKg(), 1e-9);
        assertEquals(0.1, entrega.getVolumenTotalM3(), 1e-9);
    }

    @Test
    @DisplayName("si la entidad no tiene ubicación, la entrega queda sin coordenadas (no en 0,0)")
    void sinUbicacion() {
        DonacionLogisticaDTO entrega = cliente.mapearALogisticaDTO(donacion(10, 1, 2.0, 0.1, false));

        assertNull(entrega.getLatitudDestino());
        assertNull(entrega.getLongitudDestino());
    }

    // ---- el planificador simulado

    private static Camion camion(String patente, double carga, double volumen) {
        Camion c = new Camion();
        c.setId("id-" + patente);
        c.setPatente(patente);
        c.setCapacidadCarga(carga);
        c.setCapacidadVolumen(volumen);
        c.setAltura(3.0);
        return c;
    }

    private static DonacionLogisticaDTO entrega(String id, double lat, double lon, double peso, double volumen) {
        return new DonacionLogisticaDTO(id, "dir " + id, lat, lon, peso, volumen, "Entidad " + id, "e-" + id);
    }

    private final PlanificacionService planificacion = mock(PlanificacionService.class);
    private final PlanificadorSimulado simulado = new PlanificadorSimulado(planificacion, -34.6037, -58.3816);

    @Test
    @DisplayName("reparte sin pasarse de la capacidad y deja afuera lo que no entra en ningún camión")
    void respetaCapacidad() {
        WebhookData data = simulado.planificar(List.of(
                entrega("a", -34.61, -58.39, 600, 1), entrega("b", -34.62, -58.40, 600, 1),
                entrega("c", -34.60, -58.38, 300, 1), entrega("enorme", -34.60, -58.38, 5000, 1)),
                List.of(camion("AA111AA", 1000, 10), camion("BB222BB", 1000, 10)));

        assertEquals(2, data.getRoutes().size());
        data.getRoutes().forEach(r -> assertTrue(r.getStops().size() <= 2, "cada camión lleva hasta 1000 kg"));
        assertEquals(List.of("enorme"), data.getUnassignedDeliveries().stream().map(u -> u.getDeliveryCode()).toList());
        assertEquals(PlanificadorSimulado.SIN_CAPACIDAD, data.getUnassignedDeliveries().get(0).getReason());
    }

    @Test
    @DisplayName("ordena las paradas por cercanía: desde el depósito, siempre a la más próxima")
    void ordenaPorCercania() {
        WebhookData data = simulado.planificar(List.of(
                entrega("lejos", -34.70, -58.50, 1, 0.1), entrega("cerca", -34.605, -58.385, 1, 0.1),
                entrega("medio", -34.65, -58.44, 1, 0.1)),
                List.of(camion("AA111AA", 1000, 10)));

        List<String> orden = data.getRoutes().get(0).getStops().stream().map(WebhookStop::getDeliveryCode).toList();
        assertEquals(List.of("cerca", "medio", "lejos"), orden);
        assertEquals("AA111AA", data.getRoutes().get(0).getTruckId());
    }

    @Test
    @DisplayName("el resultado se procesa por el mismo camino que el webhook del proveedor")
    void procesaComoElWebhook() {
        simulado.solicitarPlanificacion("req-1", new LotePlanificacion("req-1",
                List.of(entrega("a", -34.61, -58.39, 10, 0.1)), List.of(camion("AA111AA", 1000, 10))));

        verify(planificacion).procesarResultadoExitoso(eq("req-1"), any(WebhookData.class));
    }
}
