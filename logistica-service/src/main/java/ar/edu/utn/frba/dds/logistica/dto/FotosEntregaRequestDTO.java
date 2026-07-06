package ar.edu.utn.frba.dds.logistica.dto;

import java.util.ArrayList;
import java.util.List;

public class FotosEntregaRequestDTO {

    private String urlFoto;
    private List<String> fotos = new ArrayList<>();

    public String getUrlFoto() {
        return urlFoto;
    }

    public void setUrlFoto(String urlFoto) {
        this.urlFoto = urlFoto;
    }

    public List<String> getFotos() {
        return fotos;
    }

    public void setFotos(List<String> fotos) {
        this.fotos = fotos;
    }

    public List<String> obtenerFotos() {
        List<String> resultado = new ArrayList<>();
        if (urlFoto != null && !urlFoto.isBlank()) {
            resultado.add(urlFoto);
        }
        if (fotos != null) {
            fotos.stream()
                    .filter(foto -> foto != null && !foto.isBlank())
                    .forEach(resultado::add);
        }
        return resultado;
    }
}
