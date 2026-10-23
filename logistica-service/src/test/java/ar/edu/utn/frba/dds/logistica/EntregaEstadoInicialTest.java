package ar.edu.utn.frba.dds.logistica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class EntregaEstadoInicialTest {

    @Test
    @DisplayName("una entrega nueva arranca pendiente y puede salir en el camión")
    void arrancaPendiente() {
        Entrega entrega = new Entrega();
        assertEquals(EstadoEntrega.PENDIENTE, entrega.getEstado());

        entrega.marcarEnTraslado("camion-1");
        assertEquals(EstadoEntrega.EN_TRASLADO, entrega.getEstado());
    }

    @Test
    @DisplayName("una entrega sin estado da un error claro, no un NullPointerException")
    void sinEstadoErrorClaro() {
        Entrega entrega = new Entrega();
        entrega.setEstado(null);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> entrega.marcarEnTraslado("camion-1"));
        assertTrue(error.getMessage().contains("no tiene estado"));
    }

    @Test
    @DisplayName("informar no recibida exige que la entrega esté en traslado")
    void noRecibidaSoloDesdeTraslado() {
        Entrega entrega = new Entrega();
        assertThrows(IllegalStateException.class, () -> entrega.informarNoRecibida("nadie en domicilio"));
    }
}