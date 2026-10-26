package ar.edu.utn.frba.dds.web.forms;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;

public class DonanteForm {
    @NotBlank @Size(max = 150)
    private String nombreRazonSocial;
    @Size(max = 100)
    private String apellido;
    @Size(max = 30) @Pattern(regexp = "|[0-9+() -]{8,30}")
    private String telefono;
    @NotNull @Positive
    private Long documento;
    @NotNull @Pattern(regexp = "DNI|CUIL|CUIT")
    private String tipoDocumento = "DNI";
    @NotNull @Pattern(regexp = "HUMANO|JURIDICO")
    private String tipoDonante = "HUMANO";
    @Past @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fechaNacimiento;
    @NotBlank @Size(max = 250)
    private String direccion;
    @Size(max = 60)
    private String genero;
    @Pattern(regexp = "|GUBERNAMENTAL|ONG|EMPRESA|INSTITUCION")
    private String tipoJuridico;
    @Size(max = 100)
    private String rubro;
    @NotBlank @Email @Size(max = 200)
    private String email;

    public static DonanteForm empty() {
        return new DonanteForm();
    }

    public Map<String, Object> request() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("nombreRazonSocial", "HUMANO".equals(tipoDonante) && apellido != null && !apellido.isBlank()
                ? nombreRazonSocial + " " + apellido : nombreRazonSocial);
        body.put("documento", documento);
        body.put("tipoDocumento", tipoDocumento);
        body.put("tipoDonante", tipoDonante);
        body.put("direccion", direccion);
        if ("HUMANO".equals(tipoDonante)) {
            body.put("fechaNacimiento", fechaNacimiento);
            body.put("genero", genero);
        } else {
            body.put("tipoJuridico", tipoJuridico);
            body.put("rubro", rubro);
        }
        var contactos = new java.util.ArrayList<Map<String, Object>>();
        contactos.add(Map.of("tipo", "EMAIL", "detalle", email, "esPredeterminado", true));
        if (telefono != null && !telefono.isBlank()) contactos.add(Map.of("tipo", "TELEFONO", "detalle", telefono,
                "esPredeterminado", false));
        body.put("mediosContactos", contactos);
        return body;
    }

    public String getNombreRazonSocial() { return nombreRazonSocial; }
    public void setNombreRazonSocial(String value) { nombreRazonSocial = value; }
    public Long getDocumento() { return documento; }
    public void setDocumento(Long value) { documento = value; }
    public String getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(String value) { tipoDocumento = value; }
    public String getTipoDonante() { return tipoDonante; }
    public void setTipoDonante(String value) { tipoDonante = value; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public void setFechaNacimiento(LocalDate value) { fechaNacimiento = value; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String value) { direccion = value; }
    public String getGenero() { return genero; }
    public void setGenero(String value) { genero = value; }
    public String getTipoJuridico() { return tipoJuridico; }
    public void setTipoJuridico(String value) { tipoJuridico = value; }
    public String getRubro() { return rubro; }
    public void setRubro(String value) { rubro = value; }
    public String getEmail() { return email; }
    public void setEmail(String value) { email = value; }
    public String getApellido() { return apellido; }
    public void setApellido(String value) { apellido = value; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String value) { telefono = value; }
}
