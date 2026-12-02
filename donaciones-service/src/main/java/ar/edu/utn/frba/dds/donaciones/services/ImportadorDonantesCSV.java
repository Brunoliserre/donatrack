package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoJuridico;
import ar.edu.utn.frba.dds.donaciones.repositories.DonantePorEmail;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

@Component
public class ImportadorDonantesCSV {

    private static final String BOM = "\uFEFF";
    private static final int MAX_ERRORES = 20;
    private static final int FILAS_POR_NOTIFICACION = 50;
    private static final int EMAILS_POR_LOTE = 500;

    private final DonanteRepository donanteRepository;
    private final CuentasClient cuentasClient;
    private final NotificacionesClient notificacionesClient;
    private final TransactionTemplate transactionTemplate;

    public ImportadorDonantesCSV(DonanteRepository donanteRepository) {
        this(donanteRepository, null, null, null);
    }

    @Autowired
    public ImportadorDonantesCSV(DonanteRepository donanteRepository,
                                 CuentasClient cuentasClient,
                                 NotificacionesClient notificacionesClient,
                                 TransactionTemplate transactionTemplate) {
        this.donanteRepository = donanteRepository;
        this.cuentasClient = cuentasClient;
        this.notificacionesClient = notificacionesClient;
        this.transactionTemplate = transactionTemplate;
    }

    public List<Donante> importar(String rutaArchivo) {
        try (BufferedReader reader = Files.newBufferedReader(Path.of(rutaArchivo), StandardCharsets.UTF_8)) {
            return importar(reader, rutaArchivo, filasLeidas -> { }).donantes();
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo CSV: " + rutaArchivo, e);
        }
    }

    public ResumenImportacion importar(InputStream entrada, String nombreArchivo, IntConsumer progreso) {
        IntConsumer notificar = progreso == null ? filasLeidas -> { } : progreso;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8))) {
            return importar(reader, nombreArchivo, notificar);
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo CSV: " + nombreArchivo, e);
        }
    }

    private ResumenImportacion importar(BufferedReader reader, String origen, IntConsumer progreso)
            throws IOException {
        List<FilaCsv> filas = leerFilas(reader);
        Map<String, Donante> existentes = buscarExistentes(filas);

        List<Donante> procesados = new ArrayList<>();
        List<String> errores = new ArrayList<>();
        int creados = 0;
        int actualizados = 0;
        int omitidos = 0;
        int filasLeidas = 0;

        for (FilaCsv fila : filas) {
            filasLeidas++;
            try {
                ResultadoImportacion resultado = procesarLinea(fila.campos(), existentes);
                procesados.add(resultado.donante());
                if (resultado.creado()) {
                    creados++;
                    enviarInvitacionYBienvenida(resultado.donante(), fila.numeroLinea(), errores);
                } else {
                    actualizados++;
                }
            } catch (IllegalArgumentException e) {
                omitidos++;
                if (errores.size() < MAX_ERRORES) {
                    String error = "Fila " + fila.numeroLinea() + ": " + e.getMessage();
                    errores.add(error);
                    System.err.println("[ImportadorDonantesCSV] " + error);
                }
            }

            if (filasLeidas % FILAS_POR_NOTIFICACION == 0) {
                progreso.accept(filasLeidas);
            }
        }

        progreso.accept(filasLeidas);
        System.out.println("[ImportadorDonantesCSV] Archivo: " + origen
                + ", procesados: " + procesados.size() + ", creados: " + creados
                + ", actualizados: " + actualizados + ", omitidos: " + omitidos);

        return new ResumenImportacion(List.copyOf(procesados), procesados.size(), creados,
                actualizados, omitidos, List.copyOf(errores));
    }

    private List<FilaCsv> leerFilas(BufferedReader reader) throws IOException {
        List<FilaCsv> filas = new ArrayList<>();
        String linea;
        int numeroLinea = 0;
        boolean primeraLinea = true;

        while ((linea = reader.readLine()) != null) {
            numeroLinea++;
            if (linea.isBlank()) {
                continue;
            }
            if (primeraLinea) {
                linea = quitarBom(linea);
                if (linea.isBlank()) {
                    continue;
                }
                primeraLinea = false;
                if (esCabecera(linea)) {
                    continue;
                }
            }
            filas.add(new FilaCsv(numeroLinea, parsearCampos(linea)));
        }
        return filas;
    }

    private Map<String, Donante> buscarExistentes(List<FilaCsv> filas) {
        Set<String> emails = new LinkedHashSet<>();
        for (FilaCsv fila : filas) {
            String[] campos = fila.campos();
            if (campos.length >= 5) {
                String email = campos[4].trim();
                if (!email.isBlank()) {
                    emails.add(email);
                }
            }
        }

        Map<String, Donante> existentes = new HashMap<>();
        List<String> listaEmails = new ArrayList<>(emails);
        for (int desde = 0; desde < listaEmails.size(); desde += EMAILS_POR_LOTE) {
            int hasta = Math.min(desde + EMAILS_POR_LOTE, listaEmails.size());
            List<String> lote = listaEmails.subList(desde, hasta);
            for (DonantePorEmail encontrado : donanteRepository.buscarDonantesPorEmails(lote, TipoContacto.EMAIL)) {
                existentes.putIfAbsent(claveEmail(encontrado.getEmail()), encontrado.getDonante());
            }
        }
        return existentes;
    }

    private ResultadoImportacion procesarLinea(String[] campos, Map<String, Donante> existentes) {
        if (campos.length < 5) {
            throw new IllegalArgumentException("se esperaban al menos 5 campos y se encontraron " + campos.length);
        }

        String tipoPersona = normalizar(campos[0]);
        String tipoDoc = normalizar(campos[1]);
        String documento = campos[2].trim();
        String nombre = campos[3].trim();
        String email = campos[4].trim();
        String telefono = campos.length > 5 ? campos[5].trim() : "";

        validarRequerido(tipoPersona, "TipoPersona");
        validarRequerido(tipoDoc, "TipoDoc");
        validarRequerido(documento, "Documento");
        validarRequerido(nombre, "Nombre");
        validarRequerido(email, "Email");

        String clave = claveEmail(email);
        Donante existente = existentes.get(clave);

        if (existente != null) {
            Donante guardado = ejecutarEnTransaccion(() -> {
                Donante actual = existente.getId() != null
                        ? donanteRepository.buscarPorId(existente.getId()).orElse(existente)
                        : existente;
                actualizar(actual, nombre, telefono);
                return donanteRepository.guardar(actual);
            });
            existentes.put(clave, guardado);
            return new ResultadoImportacion(guardado, false);
        }

        Donante nuevo = crear(tipoPersona, tipoDoc, documento, nombre, email, telefono);
        Donante guardado = ejecutarEnTransaccion(() -> donanteRepository.guardar(nuevo));
        existentes.put(clave, guardado);
        return new ResultadoImportacion(guardado, true);
    }

    private <T> T ejecutarEnTransaccion(Supplier<T> accion) {
        if (transactionTemplate == null) {
            return accion.get();
        }
        return transactionTemplate.execute(status -> accion.get());
    }

    private void enviarInvitacionYBienvenida(Donante donante, int numeroLinea, List<String> errores) {
        if (cuentasClient == null || notificacionesClient == null) {
            return;
        }
        String email = donante.obtenerEmail();
        if (email == null) {
            return;
        }
        try {
            notificacionesClient.enviarBienvenida(donante, cuentasClient.invitar(donante, email));
        } catch (Exception e) {
            String error = "Fila " + numeroLinea + " (invitación/notificación): " + e.getMessage();
            System.err.println("[ImportadorDonantesCSV] " + error);
            if (errores.size() < MAX_ERRORES) {
                errores.add(error);
            }
        }
    }

    private String claveEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private void actualizar(Donante donante, String nombre, String telefono) {
        donante.setNombreRazonSocial(nombre);
        if (!telefono.isEmpty()) {
            donante.agregarMedioContacto(new MedioContacto(TipoContacto.TELEFONO, telefono));
        }
    }

    private Donante crear(String tipoPersona, String tipoDoc, String documento,
                          String nombre, String email, String telefono) {
        TipoDocumento tipoDocumento = parsearTipoDocumento(tipoDoc);
        long doc = parsearDocumento(documento);

        Donante donante;
        if ("HUMANA".equals(tipoPersona) || "HUMANO".equals(tipoPersona)) {
            donante = Donante.humano(nombre, doc, tipoDocumento, null, "", "");
        } else if ("JURIDICA".equals(tipoPersona) || "JURIDICO".equals(tipoPersona)) {
            donante = Donante.juridico(nombre, doc, tipoDocumento, TipoJuridico.EMPRESA, "");
        } else {
            throw new IllegalArgumentException("TipoPersona no reconocida: " + tipoPersona);
        }

        MedioContacto medioEmail = new MedioContacto(TipoContacto.EMAIL, email);
        donante.agregarMedioContactoPredeterminado(medioEmail);

        if (!telefono.isEmpty()) {
            donante.agregarMedioContacto(new MedioContacto(TipoContacto.TELEFONO, telefono));
        }

        return donante;
    }

    private TipoDocumento parsearTipoDocumento(String tipoDoc) {
        try {
            return TipoDocumento.valueOf(tipoDoc);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("TipoDoc no reconocido: " + tipoDoc, e);
        }
    }

    private long parsearDocumento(String documento) {
        try {
            return Long.parseLong(documento.replaceAll("[-\\s]", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Documento inválido: " + documento, e);
        }
    }

    private String[] parsearCampos(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;

        for (int i = 0; i < linea.length(); i++) {
            char caracter = linea.charAt(i);
            if (caracter == '"') {
                if (entreComillas && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else {
                    entreComillas = !entreComillas;
                }
            } else if (caracter == ',' && !entreComillas) {
                campos.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(caracter);
            }
        }
        campos.add(actual.toString());
        return campos.toArray(new String[0]);
    }

    private boolean esCabecera(String linea) {
        String primeraColumna = linea.split(",", 2)[0].trim();
        return primeraColumna.equalsIgnoreCase("TipoPersona");
    }

    private String quitarBom(String linea) {
        return linea.startsWith(BOM) ? linea.substring(BOM.length()) : linea;
    }

    private String normalizar(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
    }

    private void validarRequerido(String valor, String campo) {
        if (valor.isBlank()) {
            throw new IllegalArgumentException("el campo " + campo + " es obligatorio");
        }
    }

    public record ResumenImportacion(List<Donante> donantes, int procesados, int creados,
                                     int actualizados, int omitidos, List<String> errores) {
    }

    private record FilaCsv(int numeroLinea, String[] campos) {
    }

    private record ResultadoImportacion(Donante donante, boolean creado) {
    }
}
