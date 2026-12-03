package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadoFallido;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadRecurrente;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** La API publica si cada necesidad está satisfecha y cuánto falta, con la misma regla que usa el matchmaking. */
@DisplayName("Estado publicado de las necesidades")
class NecesidadEstadoPublicadoTest {

    private static final Subcategoria SILLAS = new Subcategoria("sillas", new Categoria("muebles", true), false);

    private static Donacion donacion(int cantidad) {
        return new Donacion(List.of(new BienUsable("Silla", "foto", SILLAS, cantidad, new UnidadMedida("unidad"), true)));
    }

    private static void asignar(Necesidad necesidad, int cantidad, LocalDate fecha) {
        necesidad.registrarAsignacionParcial(new AsignacionDonacion(donacion(cantidad), necesidad, 1.0, fecha));
    }

    private static JsonNode json(Necesidad necesidad) throws Exception {
        return new ObjectMapper().findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .valueToTree(necesidad);
    }

    @Test
    @DisplayName("una extraordinaria parcialmente cubierta informa lo recibido y lo que falta")
    void extraordinariaParcial() throws Exception {
        Necesidad necesidad = new NecesidadExtraordinaria(SILLAS, "Sillas", 5);
        asignar(necesidad, 2, LocalDate.now());

        JsonNode publicada = json(necesidad);
        assertFalse(publicada.get("satisfecha").asBoolean());
        assertEquals(2, publicada.get("cantidadRecibida").asInt());
        assertEquals(3, publicada.get("cantidadPendiente").asInt());
    }

    @Test
    @DisplayName("cubierta (o de más) queda satisfecha y sin pendiente negativo")
    void extraordinariaSatisfecha() throws Exception {
        Necesidad necesidad = new NecesidadExtraordinaria(SILLAS, "Sillas", 3);
        asignar(necesidad, 4, LocalDate.now());

        JsonNode publicada = json(necesidad);
        assertTrue(publicada.get("satisfecha").asBoolean());
        assertEquals(0, publicada.get("cantidadPendiente").asInt());
    }

    @Test
    @DisplayName("en una recurrente solo cuenta lo recibido dentro del período actual")
    void recurrenteSoloPeriodoActual() throws Exception {
        LocalDate inicio = LocalDate.now().minusDays(2);
        Necesidad necesidad = new NecesidadRecurrente(SILLAS, "Sillas", 4, 7, inicio);
        asignar(necesidad, 4, inicio.minusDays(10));   // del período anterior
        asignar(necesidad, 1, LocalDate.now());

        JsonNode publicada = json(necesidad);
        assertFalse(publicada.get("satisfecha").asBoolean());
        assertEquals(1, publicada.get("cantidadRecibida").asInt());
        assertEquals(3, publicada.get("cantidadPendiente").asInt());
    }

    @Test
    @DisplayName("datos incompletos (sin período o sin fecha de confirmación) no rompen la publicación")
    void datosIncompletos() throws Exception {
        Necesidad sinPeriodo = new NecesidadRecurrente(SILLAS, "Sillas", 2, 7, null);
        asignar(sinPeriodo, 1, LocalDate.now());
        assertEquals(2, json(sinPeriodo).get("cantidadPendiente").asInt());

        Necesidad sinFecha = new NecesidadRecurrente(SILLAS, "Sillas", 2, 7, LocalDate.now());
        asignar(sinFecha, 1, null);
        assertEquals(2, json(sinFecha).get("cantidadPendiente").asInt());
    }

    @Test
    @DisplayName("al vencer un período, la recurrente avanza automáticamente al período vigente con cobertura en 0%")
    void recurrenteSeRenuevaAlCambiarDePeriodo() throws Exception {
        LocalDate hoy = LocalDate.now();
        LocalDate inicioOriginal = hoy.minusDays(10); // período 0: [hoy-10, hoy-3], período vigente: [hoy-3, hoy+4]
        Necesidad necesidad = new NecesidadRecurrente(SILLAS, "Sillas", 4, 7, inicioOriginal);
        asignar(necesidad, 4, inicioOriginal.plusDays(1)); // cubrió por completo el período anterior

        JsonNode publicada = json(necesidad);
        assertFalse(publicada.get("satisfecha").asBoolean());
        assertEquals(0, publicada.get("cantidadRecibida").asInt());
        assertEquals(4, publicada.get("cantidadPendiente").asInt());
        assertEquals(inicioOriginal.plusDays(7).toString(), publicada.get("fechaInicioPeriodoVigente").asText());
    }

    @Test
    @DisplayName("ni extraordinaria ni recurrente suman donaciones en estado ENTREGA_FALLIDA o VENCIDA")
    void excluyeDonacionesFallidasYVencidas() {
        LocalDate hoy = LocalDate.now();
        Donacion valida = donacion(2);
        Donacion vencida = donacion(3);
        vencida.marcarVencida("Vencida en depósito");
        Donacion fallida = donacion(4);
        ReflectionTestUtils.setField(fallida, "estadoActual", new EstadoFallido());

        NecesidadExtraordinaria extraordinaria = new NecesidadExtraordinaria(SILLAS, "Sillas", 5);
        extraordinaria.registrarAsignacionParcial(new AsignacionDonacion(valida, extraordinaria, 1.0, hoy));
        extraordinaria.registrarAsignacionParcial(new AsignacionDonacion(vencida, extraordinaria, 1.0, hoy));
        extraordinaria.registrarAsignacionParcial(new AsignacionDonacion(fallida, extraordinaria, 1.0, hoy));

        assertEquals(2, extraordinaria.cantidadRecibida());
        assertFalse(extraordinaria.fueSatisfecha());

        NecesidadRecurrente recurrente = new NecesidadRecurrente(SILLAS, "Sillas", 5, 7, hoy.minusDays(1));
        recurrente.registrarAsignacionParcial(new AsignacionDonacion(valida, recurrente, 1.0, hoy));
        recurrente.registrarAsignacionParcial(new AsignacionDonacion(vencida, recurrente, 1.0, hoy));
        recurrente.registrarAsignacionParcial(new AsignacionDonacion(fallida, recurrente, 1.0, hoy));

        assertEquals(2, recurrente.cantidadRecibida());
        assertFalse(recurrente.fueSatisfecha());
    }
}
