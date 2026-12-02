package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.repositories.DonantePorEmail;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.dds.donaciones.services.CuentasClient;
import ar.edu.utn.frba.dds.donaciones.services.ImportadorDonantesCSV;
import ar.edu.utn.frba.dds.donaciones.services.NotificacionesClient;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * DonanteRepository ahora es una interfaz de Spring Data JPA (no una clase que se
 * pueda instanciar con "new"), asi que estos tests la mockean con un fake respaldado
 * por un Map en memoria, emulando lo que antes hacia el repositorio en memoria.
 */
public class ImportadorDonantesCSVTest {

    private static final String rutaArchivo = "src/test/resources/donantes_test.csv";
    private static List<Donante> donantesImportados;

    @TempDir
    Path tempDir;

    private static DonanteRepository repositorioFake(Map<Long, Donante> store, AtomicLong contador) {
        DonanteRepository repo = mock(DonanteRepository.class);
        Map<String, Donante> porEmail = new HashMap<>();
        store.values().forEach(donante -> indexarPorEmail(donante, porEmail));

        when(repo.guardar(any())).thenAnswer(inv -> {
            Donante d = inv.getArgument(0);
            if (d.getId() == null) d.setId(contador.incrementAndGet());
            store.put(d.getId(), d);
            indexarPorEmail(d, porEmail);
            return d;
        });
        when(repo.buscarPorEmail(anyString())).thenAnswer(inv ->
                Optional.ofNullable(porEmail.get(claveEmail(inv.getArgument(0)))));
        when(repo.buscarDonantesPorEmails(anyCollection(), any())).thenAnswer(inv -> {
            List<DonantePorEmail> encontrados = new ArrayList<>();
            for (String email : (Iterable<String>) inv.getArgument(0)) {
                Donante donante = porEmail.get(claveEmail(email));
                if (donante != null) {
                    encontrados.add(parEmailDonante(email, donante));
                }
            }
            return encontrados;
        });
        return repo;
    }

    private static DonantePorEmail parEmailDonante(String email, Donante donante) {
        return new DonantePorEmail() {
            @Override
            public String getEmail() {
                return email;
            }

            @Override
            public Donante getDonante() {
                return donante;
            }
        };
    }

    private static void indexarPorEmail(Donante donante, Map<String, Donante> porEmail) {
        donante.getMediosContactos().stream()
                .filter(medio -> medio.getTipo() == TipoContacto.EMAIL)
                .findFirst()
                .ifPresent(medio -> porEmail.put(claveEmail(medio.getDetalle()), donante));
    }

    private static String claveEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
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

    @Test
    @DisplayName("un archivo sin cabecera no pierde la primera fila")
    void importaArchivoSinCabecera() throws IOException {
        Path archivo = tempDir.resolve("sin_cabecera.csv");
        Files.writeString(archivo, "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,+54 11 5555-5555\n",
                StandardCharsets.UTF_8);

        Map<Long, Donante> store = new HashMap<>();
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(store, new AtomicLong()));
        List<Donante> donantes = importador.importar(archivo.toString());

        assertEquals(1, donantes.size());
        assertEquals(1, store.size());
    }

    @Test
    @DisplayName("lee UTF-8 con BOM y conserva acentos")
    void leeUtf8ConBom() throws IOException {
        Path archivo = tempDir.resolve("bom.csv");
        String contenido = "\uFEFFTipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono\n"
                + "HUMANA,DNI,28456905,Benjamín Castro,benjamíncastro8929@yahoo.com,+54 11 4379-4026\n";
        Files.writeString(archivo, contenido, StandardCharsets.UTF_8);

        Map<Long, Donante> store = new HashMap<>();
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(store, new AtomicLong()));
        List<Donante> donantes = importador.importar(archivo.toString());

        assertEquals(1, donantes.size());
        assertEquals("Benjamín Castro", donantes.get(0).getNombreRazonSocial());
    }

    @Test
    @DisplayName("ignora una linea vacia con BOM antes de la cabecera")
    void ignoraLineaBomVaciaAntesDeCabecera() {
        String contenido = "\uFEFF\nTipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n";

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(
                repositorioFake(new HashMap<>(), new AtomicLong()));
        var resumen = importador.importar(
                new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), "donantes.csv", null);

        assertEquals(1, resumen.procesados());
        assertEquals(1, resumen.creados());
    }

    @Test
    @DisplayName("soporta nombres con comas entre comillas")
    void soportaComasEntreComillas() throws IOException {
        Path archivo = tempDir.resolve("comillas.csv");
        Files.writeString(archivo, "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,\"Perez, Ana\",ana@mail.com,\n", StandardCharsets.UTF_8);

        Map<Long, Donante> store = new HashMap<>();
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(store, new AtomicLong()));
        List<Donante> donantes = importador.importar(archivo.toString());

        assertEquals(1, donantes.size());
        assertEquals("Perez, Ana", donantes.get(0).getNombreRazonSocial());
    }

    @Test
    @DisplayName("una fila invalida se omite y no aborta la importacion")
    void omiteFilaInvalidaYContinua() throws IOException {
        Path archivo = tempDir.resolve("invalida.csv");
        Files.writeString(archivo, "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n"
                + "HUMANA,DNI,NO-ES-NUMERO,Fila Rota,rota@mail.com,\n"
                + "JURIDICA,CUIT,30-12345678-9,Empresa S.A.,empresa@mail.com,\n", StandardCharsets.UTF_8);

        Map<Long, Donante> store = new HashMap<>();
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(store, new AtomicLong()));
        List<Donante> donantes = importador.importar(archivo.toString());

        assertEquals(2, donantes.size());
        assertEquals(2, store.size());
    }

    @Test
    @DisplayName("reimportar el mismo archivo no duplica donantes")
    void reimportarNoDuplicaDonantes() {
        Map<Long, Donante> store = new HashMap<>();
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(store, new AtomicLong()));

        importador.importar(rutaArchivo);
        importador.importar(rutaArchivo);

        assertEquals(3, store.size());
    }

    @Test
    @DisplayName("un email repetido dentro del mismo CSV actualiza el donante recien creado")
    void emailRepetidoEnElMismoCsvActualizaElDonante() {
        String contenido = "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Uno,ana@mail.com,\n"
                + "HUMANA,DNI,12345678,Ana Dos,ana@mail.com,\n";

        Map<Long, Donante> store = new HashMap<>();
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(
                repositorioFake(store, new AtomicLong()));
        var resumen = importador.importar(
                new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), "donantes.csv", null);

        assertEquals(2, resumen.procesados());
        assertEquals(1, resumen.creados());
        assertEquals(1, resumen.actualizados());
        assertEquals(1, store.size());
        assertEquals("Ana Dos", store.values().iterator().next().getNombreRazonSocial());
    }

    @Test
    @DisplayName("consulta los emails existentes por lote y no una vez por fila")
    void consultaEmailsExistentesPorLote() {
        StringBuilder contenido = new StringBuilder(
                "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n");
        for (int i = 0; i < 1200; i++) {
            contenido.append("HUMANA,DNI,").append(10000000 + i)
                    .append(",Persona ").append(i)
                    .append(",persona").append(i).append("@mail.com,\n");
        }

        DonanteRepository repo = mock(DonanteRepository.class);
        AtomicLong ids = new AtomicLong();
        when(repo.buscarDonantesPorEmails(anyCollection(), any())).thenReturn(List.of());
        when(repo.guardar(any())).thenAnswer(inv -> {
            Donante donante = inv.getArgument(0);
            if (donante.getId() == null) {
                donante.setId(ids.incrementAndGet());
            }
            return donante;
        });

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repo);
        var resumen = importador.importar(
                new ByteArrayInputStream(contenido.toString().getBytes(StandardCharsets.UTF_8)),
                "donantes.csv", null);

        assertEquals(1200, resumen.procesados());
        verify(repo, times(3)).buscarDonantesPorEmails(anyCollection(), any());
        verify(repo, never()).buscarPorEmail(anyString());
    }

    @Test
    @DisplayName("importa desde InputStream y notifica el progreso")
    void importaDesdeInputStreamYNotificaProgreso() {
        String contenido = "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n"
                + "HUMANA,DNI,87654321,Beto Gomez,beto@mail.com,\n";
        List<Integer> progreso = new ArrayList<>();

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(
                repositorioFake(new HashMap<>(), new AtomicLong()));
        var resumen = importador.importar(
                new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), "donantes.csv",
                progreso::add);

        assertEquals(2, resumen.procesados());
        assertEquals(2, resumen.creados());
        assertEquals(List.of(2), progreso);
    }

    @Test
    @DisplayName("el resumen cuenta creados, actualizados y omitidos")
    void resumenCuentaCreadosActualizadosYOmitidos() {
        Donante anaExistente = Donante.humano("Ana Perez", 12345678, TipoDocumento.DNI, null, "", "F");
        anaExistente.setId(1L);
        anaExistente.agregarMedioContacto(new MedioContacto(TipoContacto.EMAIL, "ana@mail.com"));
        Map<Long, Donante> store = new HashMap<>();
        store.put(1L, anaExistente);

        String contenido = "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Actualizada,ana@mail.com,\n"
                + "HUMANA,DNI,87654321,Beto Gomez,beto@mail.com,\n"
                + "HUMANA,DNI,NO-ES-NUMERO,Fila Rota,rota@mail.com,\n";

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(
                repositorioFake(store, new AtomicLong(1)));
        var resumen = importador.importar(
                new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), "donantes.csv", null);

        assertEquals(2, resumen.procesados());
        assertEquals(1, resumen.creados());
        assertEquals(1, resumen.actualizados());
        assertEquals(1, resumen.omitidos());
        assertEquals(1, resumen.errores().size());
        assertTrue(resumen.errores().get(0).contains("Fila 4"));
    }

    @Test
    @DisplayName("los errores se limitan a veinte aunque haya mas filas invalidas")
    void erroresSeLimitanAVeinte() {
        StringBuilder contenido = new StringBuilder(
                "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n");
        for (int i = 0; i < 25; i++) {
            contenido.append("HUMANA,DNI,NO-ES-NUMERO,Fila ").append(i)
                    .append(",rota").append(i).append("@mail.com,\n");
        }

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(
                repositorioFake(new HashMap<>(), new AtomicLong()));
        PrintStream originalErr = System.err;
        try {
            System.setErr(new PrintStream(OutputStream.nullOutputStream()));
            var resumen = importador.importar(
                    new ByteArrayInputStream(contenido.toString().getBytes(StandardCharsets.UTF_8)),
                    "donantes.csv", null);

            assertEquals(0, resumen.procesados());
            assertEquals(25, resumen.omitidos());
            assertEquals(20, resumen.errores().size());
        } finally {
            System.setErr(originalErr);
        }
    }

    @Test
    @DisplayName("importa el archivo de referencia de 20.000 filas")
    void importaArchivoDeReferencia() {
        String ruta = System.getProperty("donantes.csv");
        Assumptions.assumeTrue(ruta != null && !ruta.isBlank() && Files.exists(Path.of(ruta)),
                "Definir -Ddonantes.csv=<ruta> para ejecutar esta verificacion");

        Map<Long, Donante> store = new HashMap<>();
        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(repositorioFake(store, new AtomicLong()));

        PrintStream originalOut = System.out;
        List<Donante> procesados;
        try {
            System.setOut(new PrintStream(OutputStream.nullOutputStream()));
            procesados = importador.importar(ruta);
        } finally {
            System.setOut(originalOut);
        }

        assertEquals(20000, procesados.size());
        assertEquals(19986, store.size());
        assertEquals(19986, procesados.stream().map(Donante::getId).distinct().count());
        assertTrue(procesados.stream().anyMatch(d -> d.getNombreRazonSocial().contains("í")));
    }

    @Test
    @DisplayName("crea cuenta y envia bienvenida solo para donantes nuevos, no para actualizados")
    void invitaYEnviaBienvenidaSoloADonantesNuevos() {
        Donante anaExistente = Donante.humano("Ana Perez", 12345678, TipoDocumento.DNI, null, "", "F");
        anaExistente.setId(1L);
        anaExistente.agregarMedioContacto(new MedioContacto(TipoContacto.EMAIL, "ana@mail.com"));
        Map<Long, Donante> store = new HashMap<>();
        store.put(1L, anaExistente);

        CuentasClient cuentas = mock(CuentasClient.class);
        NotificacionesClient notificaciones = mock(NotificacionesClient.class);
        when(cuentas.invitar(any(Donante.class), eq("beto@mail.com")))
                .thenReturn("http://localhost:8085/auth/primer-ingreso?token=abc");

        PlatformTransactionManager txManager = mock(PlatformTransactionManager.class);
        when(txManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        TransactionTemplate txTemplate = new TransactionTemplate(txManager);

        String contenido = "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Actualizada,ana@mail.com,\n"
                + "HUMANA,DNI,87654321,Beto Gomez,beto@mail.com,\n"
                + "HUMANA,DNI,87654321,Beto Repetido,beto@mail.com,\n";

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(
                repositorioFake(store, new AtomicLong(1)), cuentas, notificaciones, txTemplate);
        var resumen = importador.importar(
                new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), "donantes.csv", null);

        assertEquals(3, resumen.procesados());
        assertEquals(1, resumen.creados());
        assertEquals(2, resumen.actualizados());
        assertTrue(resumen.errores().isEmpty());

        verify(cuentas, times(1)).invitar(any(Donante.class), eq("beto@mail.com"));
        verify(cuentas, never()).invitar(any(Donante.class), eq("ana@mail.com"));
        verify(notificaciones, times(1))
                .enviarBienvenida(any(Donante.class), eq("http://localhost:8085/auth/primer-ingreso?token=abc"));
        verify(txManager, times(3)).commit(any());
    }

    @Test
    @DisplayName("si falla la invitacion o el envio de mail de una fila, registra el error y continua")
    void errorEnInvitacionONotificacionNoAbortaImportacion() {
        Map<Long, Donante> store = new HashMap<>();
        CuentasClient cuentas = mock(CuentasClient.class);
        NotificacionesClient notificaciones = mock(NotificacionesClient.class);

        when(cuentas.invitar(any(Donante.class), eq("ana@mail.com")))
                .thenThrow(new RuntimeException("auth-service caido"));
        when(cuentas.invitar(any(Donante.class), eq("beto@mail.com")))
                .thenReturn("http://localhost:8085/auth/primer-ingreso?token=ok");
        doThrow(new RuntimeException("notificaciones-service caido"))
                .when(notificaciones).enviarBienvenida(any(Donante.class), eq("http://localhost:8085/auth/primer-ingreso?token=ok"));
        when(cuentas.invitar(any(Donante.class), eq("carla@mail.com")))
                .thenReturn("http://localhost:8085/auth/primer-ingreso?token=carla");

        String contenido = "TipoPersona,TipoDoc,Documento,Nombre,Email,Telefono\n"
                + "HUMANA,DNI,12345678,Ana Perez,ana@mail.com,\n"
                + "HUMANA,DNI,87654321,Beto Gomez,beto@mail.com,\n"
                + "HUMANA,DNI,11223344,Carla Diaz,carla@mail.com,\n";

        ImportadorDonantesCSV importador = new ImportadorDonantesCSV(
                repositorioFake(store, new AtomicLong()), cuentas, notificaciones, null);

        PrintStream originalErr = System.err;
        try {
            System.setErr(new PrintStream(OutputStream.nullOutputStream()));
            var resumen = importador.importar(
                    new ByteArrayInputStream(contenido.getBytes(StandardCharsets.UTF_8)), "donantes.csv", null);

            assertEquals(3, resumen.procesados());
            assertEquals(3, resumen.creados());
            assertEquals(0, resumen.omitidos());
            assertEquals(2, resumen.errores().size());
            assertTrue(resumen.errores().get(0).contains("Fila 2"));
            assertTrue(resumen.errores().get(1).contains("Fila 3"));
            verify(notificaciones, times(1))
                    .enviarBienvenida(any(Donante.class), eq("http://localhost:8085/auth/primer-ingreso?token=carla"));
        } finally {
            System.setErr(originalErr);
        }
    }
}
