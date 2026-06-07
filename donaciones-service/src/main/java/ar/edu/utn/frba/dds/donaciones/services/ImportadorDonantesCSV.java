package ar.edu.utn.frba.dds.donaciones.services;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Humano;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Juridico;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoJuridico;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ImportadorDonantesCSV {

    private List<Donante> donantes;

    public ImportadorDonantesCSV(List<Donante> donantesExistentes) {
        this.donantes = donantesExistentes;
    }

    public ImportadorDonantesCSV() {
        this.donantes = new ArrayList<>();
    }

    public void importar(String rutaArchivo) {
        try (BufferedReader reader = new BufferedReader(new FileReader(rutaArchivo))) {
            String linea;
            boolean primeraLinea = true;
            while ((linea = reader.readLine()) != null) {
                if (primeraLinea) {
                    primeraLinea = false;
                    continue;
                }
                procesarLinea(linea);
            }
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo CSV: " + rutaArchivo, e);
        }
    }

    private void procesarLinea(String linea) {
        String[] campos = linea.split(",");
        if (campos.length < 5) return;

        String tipoPersona = campos[0].trim();
        String tipoDoc = campos[1].trim();
        String documento = campos[2].trim();
        String nombre = campos[3].trim();
        String email = campos[4].trim();
        String telefono = campos.length > 5 ? campos[5].trim() : "";

        Donante existente = buscarPorEmail(email);

        if (existente != null) {
            actualizar(existente, nombre, telefono);
        } else {
            Donante nuevo = crear(tipoPersona, tipoDoc, documento, nombre, email, telefono);
            donantes.add(nuevo);
            simularEnvioCredenciales(email);
        }
    }

    private Donante buscarPorEmail(String email) {
        return donantes.stream()
            .filter(d -> d.getMediosContactos().stream()
                .anyMatch(m -> m.getTipo() == TipoContacto.EMAIL && m.getDetalle().equals(email)))
            .findFirst()
            .orElse(null);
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
            donante = new Humano(nombre, doc, tipoDocumento, null, "", "");
        } else if ("JURIDICA".equals(tipoPersona)){
            donante = new Juridico(nombre, doc, tipoDocumento, TipoJuridico.EMPRESA, "");
        }
        else{
            throw new Error("Tipo de Persona no reconocida como HUMANA O JURIDICA");
        }

        MedioContacto medioEmail = new MedioContacto(TipoContacto.EMAIL, email);
        donante.agregarMedioContacto(medioEmail);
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

    public List<Donante> getDonantes() {
        return donantes;
    }
}
