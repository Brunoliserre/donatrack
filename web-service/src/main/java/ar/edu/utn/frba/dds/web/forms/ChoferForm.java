package ar.edu.utn.frba.dds.web.forms;

import jakarta.validation.constraints.*;

public class ChoferForm {
    @NotBlank @Size(max = 200)
    private String nombre;
    @NotBlank @Email @Size(max = 254)
    private String email;
    /** Opcional: sin camión el chofer no ve rutas hasta que se le asigne uno. */
    private String camionId;

    public static ChoferForm empty() { return new ChoferForm(); }
    public String getNombre() { return nombre; }
    public void setNombre(String value) { nombre = value == null ? null : value.trim(); }
    public String getEmail() { return email; }
    public void setEmail(String value) { email = value == null ? null : value.trim(); }
    public String getCamionId() { return camionId; }
    public void setCamionId(String value) { camionId = value; }
}
