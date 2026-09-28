package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadoEnDeposito;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadoVencida;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Prueba el truco mas delicado que hicimos: Donacion.estadoActual (patron State)
 * NUNCA se persiste como objeto, solo el enum estadoActualTipo. Este test fuerza
 * un roundtrip real contra MySQL (flush + clear del EntityManager) para confirmar
 * que @PostLoad reconstruye el objeto EstadoDonacion correcto, no null ni generico.
 */
@SpringBootTest
@Transactional
@DisplayName("Patron State de Donacion contra MySQL real (reconstruccion via @PostLoad)")
class DonacionEstadoIntegrationTest {

    @Autowired
    private DonacionRepository donacionRepository;

    @Autowired
    private EntityManager entityManager;

    private Donacion crearYGuardarDonacion() {
        Categoria vestimenta = new Categoria("Vestimenta", true);
        Subcategoria camperas = new Subcategoria("Camperas", vestimenta, false);
        BienUsable campera = new BienUsable("Campera", null, camperas, 1, new UnidadMedida("unidad"), false);

        Donacion donacion = new Donacion(List.of(campera));
        return donacionRepository.guardar(donacion);
    }

    @Test
    @DisplayName("una donacion recien creada persiste EN_DEPOSITO y al releerla reconstruye EstadoEnDeposito real")
    void estadoInicialSePersisteYSeReconstruyeCorrectamente() {
        Donacion guardada = crearYGuardarDonacion();

        entityManager.flush();
        entityManager.clear();

        Donacion releida = donacionRepository.buscarPorId(guardada.getId()).orElseThrow();

        assertInstanceOf(EstadoEnDeposito.class, releida.getEstado(),
                "el objeto de comportamiento debe reconstruirse desde el enum, no venir null ni generico");
        assertEquals(EstadosDonacion.EN_DEPOSITO, releida.getEstado().getTipo());

        // el objeto reconstruido debe ser completamente funcional, no un shell vacio
        assertDoesNotThrow(() -> releida.marcarVencida("vencio en deposito"));
    }

    @Test
    @DisplayName("marcarVencida despues de releer actualiza el enum en base y agrega historial real")
    void transicionDeEstadoDespuesDeReleerPersisteCorrectamente() {
        Donacion guardada = crearYGuardarDonacion();

        entityManager.flush();
        entityManager.clear();

        Donacion releida = donacionRepository.buscarPorId(guardada.getId()).orElseThrow();
        releida.marcarVencida("productos vencidos en deposito");
        donacionRepository.guardar(releida);

        entityManager.flush();
        entityManager.clear();

        Donacion releidaOtraVez = donacionRepository.buscarPorId(guardada.getId()).orElseThrow();

        assertInstanceOf(EstadoVencida.class, releidaOtraVez.getEstado());
        assertEquals(EstadosDonacion.VENCIDA, releidaOtraVez.getEstado().getTipo());
        assertEquals(1, releidaOtraVez.getHistorialEstados().size(),
                "el cambio de estado deberia haber quedado registrado en Historial_Estados_Donaciones");
        assertEquals("productos vencidos en deposito", releidaOtraVez.getHistorialEstados().get(0).getJustificacion());
    }
}
