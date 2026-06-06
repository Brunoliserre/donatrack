package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Humano;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.services.ImportadorDonantesCSV;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ImportadorDonantesCSVTest {

    private static final String rutaArchivo = "src/test/resources/donantes_test.csv";
    private static List<Donante> donantesImportados;

    @BeforeAll
    static void importarCSV() {
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV();
        importador.importar(rutaArchivo);
        donantesImportados = importador.getDonantes();
    }

    @Test
    void importaTresDonantesSinRepetidos() {
        assertEquals(3, donantesImportados.size());
    }

    @Test
    void actualizaDonanteExistente() {
        Donante anaExistente = new Humano("Ana Perez", 12345678, TipoDocumento.DNI, null, "Calle Falsa 123", "F");
        anaExistente.agregarMedioContacto(new MedioContacto(TipoContacto.EMAIL, "ana@mail.com"));

        List<Donante> existentes = new ArrayList<>(List.of(anaExistente));
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(existentes);
        importador.importar(rutaArchivo);

        assertEquals("Ana Perez Actualizada", anaExistente.getNombreRazonSocial());
    }

    @Test
    void creaDonanteJuridico() {
        Donante juridico = donantesImportados.stream()
            .filter(d -> d.getNombreRazonSocial().equals("Arcos Plateados S.A."))
            .findFirst()
            .orElse(null);
        assertNotNull(juridico);
    }
}
