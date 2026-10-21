package ar.edu.utn.frba.dds.web.forms;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CargaForm {
    @NotNull @Positive private Long donanteId;
    @NotBlank @Size(max = 250) private String descripcion;
    @Valid @NotEmpty @Size(max = 50)
    private List<BienForm> bienes = new ArrayList<>(List.of(new BienForm()));

    public static CargaForm empty() { return new CargaForm(); }
    public Map<String, Object> request() {
        return Map.of("descripcion", descripcion, "bienes", bienes.stream().map(BienForm::request).toList());
    }
    public static Map<String, Object> subcategoriaRequest(String categoria, String nombre, boolean perecedera) {
        return Map.of("nombre", nombre, "esPerecedera", perecedera,
                "categoria", Map.of("nombre", categoria, "sabeEstado", !perecedera));
    }
    public Long getDonanteId() { return donanteId; }
    public void setDonanteId(Long value) { donanteId = value; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String value) { descripcion = value; }
    public List<BienForm> getBienes() { return bienes; }
    public void setBienes(List<BienForm> value) { bienes = value; }
}
