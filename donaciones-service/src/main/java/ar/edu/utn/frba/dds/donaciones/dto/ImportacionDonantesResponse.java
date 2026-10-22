package ar.edu.utn.frba.dds.donaciones.dto;

import java.util.List;

public record ImportacionDonantesResponse(
        int procesados,
        int creados,
        int actualizados,
        int omitidos,
        List<String> errores) {

    public ImportacionDonantesResponse {
        errores = errores == null ? List.of() : List.copyOf(errores);
    }
}
