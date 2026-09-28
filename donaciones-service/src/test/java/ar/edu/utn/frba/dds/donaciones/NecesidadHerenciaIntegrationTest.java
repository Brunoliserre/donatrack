package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadRecurrente;
import ar.edu.utn.frba.dds.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Igual que con Bien, Necesidad/NecesidadExtraordinaria/NecesidadRecurrente usan
 * SINGLE_TABLE. Este test confirma que la tabla "necesidades" queda aplanada y
 * que al releer se reconstruye el subtipo correcto, con las columnas propias de
 * NecesidadRecurrente (duracion_dias_periodo, fecha_inicio_periodo) intactas.
 */
@SpringBootTest
@Transactional
@DisplayName("Herencia SINGLE_TABLE de Necesidad contra MySQL real")
class NecesidadHerenciaIntegrationTest {

    @Autowired
    private EntidadBeneficiariaRepository entidadRepository;

    @Autowired
    private NecesidadRepository necesidadRepository;

    @Autowired
    private EntityManager entityManager;

    private EntidadBeneficiaria crearEntidad() {
        return entidadRepository.guardar(new EntidadBeneficiaria("Comedor Sonrisas", "Calle 123"));
    }

    @Test
    @DisplayName("una NecesidadExtraordinaria se guarda y se relee como tal")
    void necesidadExtraordinariaMantieneSuSubtipo() {
        Categoria mobiliario = new Categoria("Mobiliario", true);
        Subcategoria sillas = new Subcategoria("Sillas", mobiliario, false);

        EntidadBeneficiaria entidad = crearEntidad();
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(sillas, "30 sillas por inundacion", 30);
        entidad.registrarNecesidad(necesidad);
        Necesidad guardada = necesidadRepository.guardar(necesidad);

        entityManager.flush();
        entityManager.clear();

        Necesidad releida = necesidadRepository.buscarPorId(guardada.getId()).orElseThrow();

        assertInstanceOf(NecesidadExtraordinaria.class, releida);
        assertEquals(30, releida.getCantidadRequerida());
        assertEquals("Sillas", releida.getSubcategoria().getNombre());
    }

    @Test
    @DisplayName("una NecesidadRecurrente se guarda y se relee con su duracion y fecha de periodo intactas")
    void necesidadRecurrenteMantieneSuSubtipoYSusDatosDePeriodo() {
        Categoria alimentos = new Categoria("Alimentos", false);
        Subcategoria fideos = new Subcategoria("Fideos", alimentos, true);
        LocalDate inicioPeriodo = LocalDate.now();

        EntidadBeneficiaria entidad = crearEntidad();
        NecesidadRecurrente necesidad = new NecesidadRecurrente(fideos, "100 paquetes semanales", 100, 7, inicioPeriodo);
        entidad.registrarNecesidad(necesidad);
        Necesidad guardada = necesidadRepository.guardar(necesidad);

        entityManager.flush();
        entityManager.clear();

        Necesidad releida = necesidadRepository.buscarPorId(guardada.getId()).orElseThrow();

        assertInstanceOf(NecesidadRecurrente.class, releida);
        NecesidadRecurrente recurrente = (NecesidadRecurrente) releida;
        assertEquals(7, recurrente.getDuracionDiasPeriodo());
        assertEquals(inicioPeriodo, recurrente.getFechaInicioPeriodo());
    }
}
