package ar.edu.utn.frba.dds.logistica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.models.entities.choferes.Chofer;
import ar.edu.utn.frba.dds.logistica.repositories.CamionRepository;
import ar.edu.utn.frba.dds.logistica.repositories.ChoferRepository;
import ar.edu.utn.frba.dds.logistica.repositories.SecuenciaChoferes;
import ar.edu.utn.frba.dds.logistica.services.ChoferService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Alta de choferes (la pide el auth-service) y el camión fijo que maneja cada uno. */
@DisplayName("Choferes")
class ChoferServiceTest {

    private ChoferRepository choferes;
    private CamionRepository camiones;
    private ChoferService servicio;

    @BeforeEach
    void preparar() {
        choferes = mock(ChoferRepository.class);
        camiones = mock(CamionRepository.class);
        SecuenciaChoferes secuencia = mock(SecuenciaChoferes.class);
        when(secuencia.proximoId()).thenReturn(7L);
        when(camiones.existsById("cam-1")).thenReturn(true);
        when(choferes.save(any())).thenAnswer(llamada -> llamada.getArgument(0));
        servicio = new ChoferService(choferes, camiones, secuencia);
    }

    @Test
    @DisplayName("el alta le da un id numérico (su business_id), normaliza el email y guarda el camión")
    void alta() {
        Chofer chofer = servicio.crear("  Ana Pérez ", " Ana@Flota.COM ", "cam-1");

        assertEquals(7L, chofer.getId());
        assertEquals("Ana Pérez", chofer.getNombre());
        assertEquals("ana@flota.com", chofer.getEmail());
        assertTrue(chofer.manejaCamion("cam-1"));
    }

    @Test
    @DisplayName("se puede dar de alta sin camión, pero no con uno inexistente ni con un email repetido")
    void altaInvalida() {
        assertNull(servicio.crear("Ana", "ana@flota.com", "").getCamionId());

        assertThrows(IllegalArgumentException.class, () -> servicio.crear("Ana", "otra@flota.com", "no-existe"));
        when(choferes.findByEmail("ana@flota.com")).thenReturn(Optional.of(new Chofer()));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear("Ana", "ANA@flota.com", "cam-1"));
        assertThrows(IllegalArgumentException.class, () -> servicio.crear(" ", "x@flota.com", "cam-1"));
    }

    @Test
    @DisplayName("el administrador cambia el camión del chofer o lo deja sin camión")
    void asignarCamion() {
        Chofer chofer = new Chofer();
        chofer.setId(7L);
        when(choferes.findById(7L)).thenReturn(Optional.of(chofer));

        servicio.asignarCamion(7L, "cam-1");
        assertTrue(chofer.manejaCamion("cam-1"));
        servicio.asignarCamion(7L, " ");
        assertNull(chofer.getCamionId());

        assertThrows(IllegalArgumentException.class, () -> servicio.asignarCamion(7L, "no-existe"));
    }

    @Test
    @DisplayName("al eliminar un camión, sus choferes quedan sin camión")
    void liberarCamion() {
        Chofer chofer = new Chofer();
        chofer.setCamionId("cam-1");
        when(choferes.findByCamionId("cam-1")).thenReturn(List.of(chofer));

        servicio.liberarCamion("cam-1");

        assertNull(chofer.getCamionId());
        verify(choferes).saveAll(List.of(chofer));
    }

    @Test
    @DisplayName("un chofer inexistente no se puede modificar")
    void choferInexistente() {
        assertThrows(IllegalArgumentException.class, () -> servicio.asignarCamion(99L, "cam-1"));
        verify(choferes, never()).save(any());
    }
}
