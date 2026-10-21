package ar.edu.utn.frba.dds.web.forms;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;

public class NecesidadForm {
    @NotNull @Pattern(regexp = "extraordinaria|recurrente")
    private String tipo = "extraordinaria";
    @NotBlank @Size(max = 250)
    private String descripcion;
    @NotBlank @Size(max = 100)
    private String categoria;
    @NotBlank @Size(max = 100)
    private String subcategoria;
    private boolean perecedera;
    @NotNull @Positive
    private Integer cantidadRequerida;
    @Positive
    private Integer duracionDiasPeriodo;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaInicioPeriodo;
    public static NecesidadForm empty() {
        return new NecesidadForm();
    }

    public Map<String, Object> request() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("descripcion", descripcion);
        body.put("subcategoria", CargaForm.subcategoriaRequest(categoria, subcategoria, perecedera));
        body.put("cantidadRequerida", cantidadRequerida);
        if ("recurrente".equals(tipo)) {
            body.put("duracionDiasPeriodo", duracionDiasPeriodo);
            body.put("fechaInicioPeriodo", fechaInicioPeriodo);
        }
        return body;
    }

    public String getTipo() { return tipo; }
    public void setTipo(String value) { tipo = value; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String value) { descripcion = value; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String value) { categoria = value; }
    public String getSubcategoria() { return subcategoria; }
    public void setSubcategoria(String value) { subcategoria = value; }
    public boolean isPerecedera() { return perecedera; }
    public void setPerecedera(boolean value) { perecedera = value; }
    public Integer getCantidadRequerida() { return cantidadRequerida; }
    public void setCantidadRequerida(Integer value) { cantidadRequerida = value; }
    public Integer getDuracionDiasPeriodo() { return duracionDiasPeriodo; }
    public void setDuracionDiasPeriodo(Integer value) { duracionDiasPeriodo = value; }
    public LocalDate getFechaInicioPeriodo() { return fechaInicioPeriodo; }
    public void setFechaInicioPeriodo(LocalDate value) { fechaInicioPeriodo = value; }
}
