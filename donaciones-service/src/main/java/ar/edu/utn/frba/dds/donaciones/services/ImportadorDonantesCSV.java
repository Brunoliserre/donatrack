package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoJuridico;
import ar.edu.utn.frba.dds.donaciones.repositories.DonanteRepository;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class ImportadorDonantesCSV {

    private final DonanteRepository donanteRepository;

    public ImportadorDonantesCSV(DonanteRepository donanteRepository) {
        this.donanteRepository = donanteRepository;
    }

    public List<Donante> importar(String rutaArchivo) {
        List<Donante> procesados = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(rutaArchivo))) {
            String linea;
            boolean primeraLinea = true;
            while ((linea = reader.readLine()) != null) {
                if (primeraLinea) {
                    primeraLinea = false;
                    continue;
                }
                Donante procesado = procesarLinea(linea);
                if (procesado != null) procesados.add(procesado);
            }
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo CSV: " + rutaArchivo, e);
        }
        return procesados;
    }

    private Donante procesarLinea(String linea) {
        String[] campos = linea.split(",");
        if (campos.length < 5) return null;

        String tipoPersona = campos[0].trim();
        String tipoDoc = campos[1].trim();
        String documento = campos[2].trim();
        String nombre = campos[3].trim();
        String email = campos[4].trim();
        String telefono = campos.length > 5 ? campos[5].trim() : "";

        // Busqueda real contra la base (no en memoria), necesario para archivos de 10.000+ filas.
        Donante existente = donanteRepository.buscarPorEmail(email).orElse(null);

        if (existente != null) {
            actualizar(existente, nombre, telefono);
            return donanteRepository.guardar(existente);
        } else {
            Donante nuevo = crear(tipoPersona, tipoDoc, documento, nombre, email, telefono);
            Donante guardado = donanteRepository.guardar(nuevo);
            simularEnvioCredenciales(email);
            return guardado;
        }
    }

    private void actualizar(Donante donante, String nombre, String telefono) {
        donante.setNombreRazonSocial(nombre);
        if (!telefono.isEmpty()) {
            donante.agregarMedioContacto(new MedioContacto(TipoContacto.TELEFONO, telefono));
        }
    }

    private Donante crear(String tipoPersona, String tipoDoc, String documento,
                          String nombre, String email, String telefono) {
        TipoDocumento tipoDocumento = TipoDocumento.valueOf(tipoDoc);
        long doc = parsearDocumento(documento);

        Donante donante;
        if ("HUMANA".equals(tipoPersona)) {
            donante = Donante.humano(nombre, doc, tipoDocumento, null, "", "");
        } else if ("JURIDICA".equals(tipoPersona)){
            donante = Donante.juridico(nombre, doc, tipoDocumento, TipoJuridico.EMPRESA, "");
        }
        else{
            throw new Error("Tipo de Persona no reconocida como HUMANA O JURIDICA");
        }

        MedioContacto medioEmail = new MedioContacto(TipoContacto.EMAIL, email);
        donante.agregarMedioContactoPredeterminado(medioEmail);

        if (!telefono.isEmpty()) {
            donante.agregarMedioContacto(new MedioContacto(TipoContacto.TELEFONO, telefono));
        }

        return donante;
    }

    private long parsearDocumento(String documento) {
        try {
            return Long.parseLong(documento.replaceAll("-", "").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void simularEnvioCredenciales(String email) {
        System.out.println("[CREDENCIALES] Enviando credenciales a: " + email);
    }
}
