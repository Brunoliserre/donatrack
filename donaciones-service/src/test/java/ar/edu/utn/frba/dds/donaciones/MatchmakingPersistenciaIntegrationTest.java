package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.MatchmakingService;
import ar.edu.utn.frba.dds.donaciones.services.NotificacionesClient;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/**
 * Confirmar una asignación contra MySQL real. El ranking y la confirmación son pedidos distintos (el EntityManager
 * se limpia entre uno y otro), y se cuentan las filas de la tabla: la asignación cuelga de la donación y de la
 * necesidad con cascade, y guardarla por los dos lados la insertaba dos veces, lo que después impedía leer la donación.
 */
@SpringBootTest
@Transactional
@DisplayName("Matchmaking: confirmar una asignación persiste una sola vez (MySQL real)")
class MatchmakingPersistenciaIntegrationTest {

    @Autowired MatchmakingService service;
    @Autowired DonacionService donacionService;
    @Autowired DonacionRepository donaciones;
    @Autowired NecesidadRepository necesidades;
    @Autowired EntidadBeneficiariaRepository entidades;
    @Autowired EntityManager em;
    @MockitoBean NotificacionesClient notificaciones;

    private Long donacionId;
    private Long necesidadId;

    private void datos() {
        EntidadBeneficiaria entidad = entidades.guardar(new EntidadBeneficiaria("Entidad de prueba", "Calle 1"));
        Necesidad necesidad = new NecesidadExtraordinaria(subcategoria(), "abrigo", 5);
        necesidad.setEntidadBeneficiaria(entidad);
        necesidadId = necesidades.guardar(necesidad).getId();
        Donacion donacion = new Donacion(List.of(
                new BienUsable("Campera", null, subcategoria(), 2, new UnidadMedida("unidad"), true)));
        donacionId = donaciones.guardar(donacion).getId();
        em.flush();
        em.clear();
    }

    private static Subcategoria subcategoria() {
        return new Subcategoria("abrigo-prop", new Categoria("ropa-prop", true), false);
    }

    private long filasDeAsignacion() {
        return (Long) em.createQuery("select count(a) from AsignacionDonacion a where a.donacion.id = :id")
                .setParameter("id", donacionId).getSingleResult();
    }

    @Test
    @DisplayName("una confirmación deja una sola asignación y la donación se puede volver a leer")
    void confirmarPersisteUnaSolaAsignacion() {
        datos();
        service.ejecutarParaDonacion(donacionId);
        em.clear(); // otro pedido: la necesidad se vuelve a cargar y es otro objeto con el mismo id

        service.confirmarAsignacion(donacionId, necesidadId);
        em.flush();
        em.clear();

        assertEquals(1, filasDeAsignacion(), "la asignación se insertó más de una vez");
        Donacion releida = donaciones.buscarPorId(donacionId).orElseThrow();
        assertEquals(EstadosDonacion.ASIGNACION_REALIZADA, releida.getEstado().getTipo());
        assertNotNull(releida.getAsignacion());
        assertEquals(necesidadId, releida.getAsignacion().getNecesidad().getId());
    }

    @Test
    @DisplayName("la necesidad ve su asignación al recargarse")
    void laNecesidadVeSuAsignacion() {
        datos();
        service.ejecutarParaDonacion(donacionId);
        em.clear();
        service.confirmarAsignacion(donacionId, necesidadId);
        em.flush();
        em.clear();

        Necesidad releida = necesidades.buscarPorId(necesidadId).orElseThrow();
        assertEquals(1, releida.getAsignaciones().size());
    }

    @Test
    @DisplayName("asignar -> entrega fallida -> reasignar -> listar donaciones no duplica AsignacionDonacion")
    void reasignarTrasEntregaFallidaNoDuplicaAsignacion() {
        datos();
        service.ejecutarParaDonacion(donacionId);
        em.clear();
        service.confirmarAsignacion(donacionId, necesidadId);
        em.flush();
        em.clear();

        donacionService.reportarEntregaFallida(donacionId, "Domicilio cerrado");
        em.flush();
        em.clear();

        assertEquals(0, filasDeAsignacion(), "al fallar la entrega debe limpiarse la asignación previa");
        assertEquals(EstadosDonacion.EN_DEPOSITO, donaciones.buscarPorId(donacionId).orElseThrow().getEstado().getTipo());

        service.ejecutarParaDonacion(donacionId);
        em.clear();
        service.confirmarAsignacion(donacionId, necesidadId);
        em.flush();
        em.clear();

        assertEquals(1, filasDeAsignacion(), "al reasignar debe quedar una sola fila de asignación");
        Donacion listada = donacionService.listarTodas().stream()
                .filter(d -> donacionId.equals(d.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(EstadosDonacion.ASIGNACION_REALIZADA, listada.getEstado().getTipo());
        assertNotNull(listada.getAsignacion());
    }
}
