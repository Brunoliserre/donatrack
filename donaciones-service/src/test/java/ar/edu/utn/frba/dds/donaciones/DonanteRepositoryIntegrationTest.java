package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test de integracion real: levanta todo el contexto de Spring y pega contra un
 * MySQL de verdad (donaciones_test_db), no una base en memoria. Necesita MySQL
 * corriendo localmente y DB_PASSWORD seteada como variable de entorno antes de
 * correr "mvn test". @Transactional hace rollback automatico al final de cada
 * test, asi que no deja basura en la base entre corridas.
 */
@SpringBootTest
@Transactional
@DisplayName("Persistencia de Donante contra MySQL real")
class DonanteRepositoryIntegrationTest {

    @Autowired
    private DonanteRepository donanteRepository;

    @Test
    @DisplayName("se guarda un donante con su medio de contacto en cascada y se recupera completo por id")
    void guardaYRecuperaUnDonanteConSuMedioDeContacto() {
        Donante donante = Donante.humano("Ana Perez", 12345678L, TipoDocumento.DNI,
                LocalDate.of(1990, 1, 1), "Calle Falsa 123", "F");
        donante.agregarMedioContactoPredeterminado(new MedioContacto(TipoContacto.EMAIL, "ana@mail.com"));

        Donante guardado = donanteRepository.guardar(donante);
        assertNotNull(guardado.getId(), "Hibernate deberia haber asignado un id autoincremental real");

        Optional<Donante> recuperado = donanteRepository.buscarPorId(guardado.getId());
        assertTrue(recuperado.isPresent());
        assertEquals("Ana Perez", recuperado.get().getNombreRazonSocial());
        assertEquals(1, recuperado.get().getMediosContactos().size(),
                "el medio de contacto deberia haberse guardado en cascada");
    }

    @Test
    @DisplayName("buscarPorEmail encuentra al donante por su email y no encuentra uno inexistente")
    void buscaPorEmailUsandoLaQueryReal() {
        Donante donante = Donante.humano("Pepe Lopez", 87654321L, TipoDocumento.DNI,
                LocalDate.of(1985, 5, 5), "Otra Calle 456", "M");
        donante.agregarMedioContactoPredeterminado(new MedioContacto(TipoContacto.EMAIL, "pepe@mail.com"));
        donanteRepository.guardar(donante);

        Optional<Donante> encontrado = donanteRepository.buscarPorEmail("pepe@mail.com");
        assertTrue(encontrado.isPresent(), "la query JPQL con JOIN a mediosContactos deberia encontrarlo");

        Optional<Donante> inexistente = donanteRepository.buscarPorEmail("no-existe@mail.com");
        assertTrue(inexistente.isEmpty());
    }

    @Test
    @DisplayName("buscarDonantesPorEmails recupera varios donantes en una sola consulta")
    void buscaDonantesPorEmailsEnLote() {
        Donante ana = Donante.humano("Ana Lote", 11111111L, TipoDocumento.DNI,
                LocalDate.of(1990, 1, 1), "", "");
        ana.agregarMedioContactoPredeterminado(new MedioContacto(TipoContacto.EMAIL, "ana.lote@mail.com"));
        donanteRepository.guardar(ana);

        Donante beto = Donante.humano("Beto Lote", 22222222L, TipoDocumento.DNI,
                LocalDate.of(1991, 2, 2), "", "");
        beto.agregarMedioContactoPredeterminado(new MedioContacto(TipoContacto.EMAIL, "beto.lote@mail.com"));
        donanteRepository.guardar(beto);

        var encontrados = donanteRepository.buscarDonantesPorEmails(
                List.of("ana.lote@mail.com", "beto.lote@mail.com", "nadie@mail.com"), TipoContacto.EMAIL);

        assertEquals(2, encontrados.size());
        assertTrue(encontrados.stream().anyMatch(par ->
                par.getEmail().equals("ana.lote@mail.com")
                        && par.getDonante().getNombreRazonSocial().equals("Ana Lote")));
        assertTrue(encontrados.stream().anyMatch(par ->
                par.getEmail().equals("beto.lote@mail.com")
                        && par.getDonante().getNombreRazonSocial().equals("Beto Lote")));
    }
}
