package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.services.ImportadorDonantesCSV;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * DonanteRepository ahora es una interfaz de Spring Data JPA (no una clase que se
 * pueda instanciar con "new"), asi que estos tests la mockean con un fake respaldado
 * por un Map en memoria, emulando lo que antes hacia el repositorio en memoria.
 */
public class ImportadorDonantesCSVTest {

    private static final String rutaArchivo = "src/test/resources/donantes_test.csv";
    private static List<Donante> donantesImportados;

    private static DonanteRepository repositorioFake(Map<Long, Donante> store, AtomicLong contador) {
        DonanteRepository repo = mock(DonanteRepository.class);
        when(repo.guardar(any())).thenAnswer(inv -> {
            Donante d = inv.getArgument(0);
            if (d.getId() == null) d.setId(contador.incrementAndGet());
            store.put(d.getId(), d);
            return d;
        });
        when(repo.buscarPorEmail(anyString())).thenAnswer(inv -> {
            String email = inv.getArgument(0);
            return store.values().stream()
                .filter(d -> d.getMediosContactos().stream()
                    .anyMatch(m -> m.getTipo() == TipoContacto.EMAIL && m.getDetalle().equals(email)))
                .findFirst();
        });
        return repo;
    }

    @BeforeAll
    static void importarCSV() {
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(new HashMap<>(), new AtomicLong()));
        donantesImportados = importador.importar(rutaArchivo);
    }

    @Test
    @DisplayName("el CSV de prueba importa tres donantes sin duplicados")
    void importaTresDonantesSinRepetidos() {
        assertEquals(3, donantesImportados.size());
    }

    @Test
    @DisplayName("si el email ya existe, se actualiza el donante en vez de crear uno nuevo")
    void actualizaDonanteExistente() {
        Donante anaExistente = Donante.humano("Ana Perez", 12345678, TipoDocumento.DNI, null, "Calle Falsa 123", "F");
        anaExistente.setId(1L);
        anaExistente.agregarMedioContacto(new MedioContacto(TipoContacto.EMAIL, "ana@mail.com"));

        Map<Long, Donante> store = new HashMap<>();
        store.put(1L, anaExistente);

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(store, new AtomicLong(1)));
        importador.importar(rutaArchivo);

        assertEquals("Ana Perez Actualizada", anaExistente.getNombreRazonSocial());
    }

    @Test
    @DisplayName("una fila con tipo JURIDICA crea un donante juridico")
    void creaDonanteJuridico() {
        Donante juridico = donantesImportados.stream()
            .filter(d -> d.getNombreRazonSocial().equals("Arcos Plateados S.A."))
            .findFirst()
            .orElse(null);
        assertNotNull(juridico);
    }
}
