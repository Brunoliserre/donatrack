package ar.edu.utn.frba.dds.web.forms;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;

public class BienForm {
    @NotBlank @Size(max = 250) private String descripcion;
    @NotBlank @Size(max = 100) private String categoria;
    @NotBlank @Size(max = 100) private String subcategoria;
    @NotNull @Positive private Integer cantidad;
    @NotBlank @Size(max = 40) private String unidadMedida = "unidades";
    private boolean perecedera;
    private boolean usado;
    @Size(max = 1000) @Pattern(regexp = "|https?://[^\\s]+") private String foto;
    @FutureOrPresent @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate fechaDeVencimiento;
    /** Por unidad, para planificar las rutas con la capacidad de los camiones. Opcionales: si faltan, se estiman. */
    @Positive @Max(100000) private Double pesoKg;
    @Positive @Max(1000) private Double volumenM3;

    public Map<String, Object> request() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("descripcion", descripcion);
        body.put("subcategoria", CargaForm.subcategoriaRequest(categoria, subcategoria, perecedera));
        body.put("cantidad", cantidad);
        body.put("unidadMedida", Map.of("nombre", unidadMedida));
        body.put("usado", usado);
        body.put("fechaDeVencimiento", fechaDeVencimiento);
        body.put("foto", foto);
        body.put("pesoKgPorUnidad", pesoKg);
        body.put("volumenM3PorUnidad", volumenM3);
        return body;
    }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String value) { descripcion = value; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String value) { categoria = value; }
    public String getSubcategoria() { return subcategoria; }
    public void setSubcategoria(String value) { subcategoria = value; }
    public Integer getCantidad() { return cantidad; }
    public void setCantidad(Integer value) { cantidad = value; }
    public String getUnidadMedida() { return unidadMedida; }
    public void setUnidadMedida(String value) { unidadMedida = value; }
    public boolean isPerecedera() { return perecedera; }
    public void setPerecedera(boolean value) { perecedera = value; }
    public boolean isUsado() { return usado; }
    public void setUsado(boolean value) { usado = value; }
    public LocalDate getFechaDeVencimiento() { return fechaDeVencimiento; }
    public void setFechaDeVencimiento(LocalDate value) { fechaDeVencimiento = value; }
    public String getFoto() { return foto; }
    public void setFoto(String value) { foto = value; }
    public Double getPesoKg() { return pesoKg; }
    public void setPesoKg(Double value) { pesoKg = value; }
    public Double getVolumenM3() { return volumenM3; }
    public void setVolumenM3(Double value) { volumenM3 = value; }
}
