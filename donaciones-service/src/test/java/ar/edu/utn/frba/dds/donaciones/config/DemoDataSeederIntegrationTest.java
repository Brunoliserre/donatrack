package ar.edu.utn.frba.dds.donaciones.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse.EntregaReciente;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import ar.edu.utn.frba.dds.donaciones.services.LandingPublicService;
import jakarta.persistence.EntityManager;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;

/** Contra MySQL real: lo que siembra el seeder es lo que la landing termina mostrando. */
@SpringBootTest
@Transactional
class DemoDataSeederIntegrationTest {
    @Autowired DonacionRepository donaciones;
    @Autowired DonanteRepository donantes;
    @Autowired EntidadBeneficiariaRepository entidades;
    @Autowired NecesidadRepository necesidades;
    @Autowired PlatformTransactionManager transacciones;
    @Autowired LandingPublicService landing;
    @Autowired EntityManager em;

    private DemoDataSeeder seeder() {
        return new DemoDataSeeder(donaciones, donantes, entidades, necesidades, transacciones);
    }

    @Test
    @DisplayName("la landing muestra las 4 entregas sembradas, con sus bienes y sus entidades")
    void laLandingMuestraLoSembrado() {
        LandingPublicResponse antes = landing.landing();

        seeder().cargar();
        em.flush();
        em.clear(); // fuerza releer todo desde la base

        LandingPublicResponse despues = landing.landing();
        assertEquals(antes.donacionesEntregadas() + 4, despues.donacionesEntregadas());
        assertEquals(antes.bienesDistribuidos() + 47, despues.bienesDistribuidos()); // 12 + 4 + 30 + 1
        assertEquals(antes.donantesRegistrados() + 3, despues.donantesRegistrados());
        assertFalse(despues.fechasIncompletas());

        Set<String> destinos = despues.recientes().stream().map(EntregaReciente::destino).collect(Collectors.toSet());
        assertTrue(destinos.containsAll(Set.of("Comedor Sol", "Hogar Esperanza")), destinos.toString());
        assertTrue(despues.recientes().size() <= 4);
    }

    @Test
    @DisplayName("además deja donaciones en otros estados para el resto de las pantallas")
    void dejaDonacionesEnOtrosEstados() {
        long enDeposito = donaciones.findByEstadoActualTipo(EstadosDonacion.EN_DEPOSITO).size();
        long asignadas = donaciones.findByEstadoActualTipo(EstadosDonacion.ASIGNACION_REALIZADA).size();

        seeder().cargar();
        em.flush();
        em.clear();

        assertEquals(enDeposito + 1, donaciones.findByEstadoActualTipo(EstadosDonacion.EN_DEPOSITO).size());
        assertEquals(asignadas + 1, donaciones.findByEstadoActualTipo(EstadosDonacion.ASIGNACION_REALIZADA).size());
    }
}
