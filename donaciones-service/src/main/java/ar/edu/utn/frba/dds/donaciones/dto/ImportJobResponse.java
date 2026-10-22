package ar.edu.utn.frba.dds.donaciones.dto;

import java.util.UUID;

public record ImportJobResponse(
        UUID id,
        EstadoImportJob estado,
        String nombreArchivo,
        int totalFilas,
        int filasLeidas,
        ImportacionDonantesResponse resultado,
        String error) {
}
