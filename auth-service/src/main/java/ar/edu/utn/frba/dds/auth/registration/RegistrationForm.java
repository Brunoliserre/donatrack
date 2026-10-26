package ar.edu.utn.frba.dds.auth.registration;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;

public class RegistrationForm {
    @NotNull @Pattern(regexp = "DONANTE|ENTIDAD", message = "Seleccioná donante o entidad.")
    private String role = "DONANTE";
    @NotNull @Pattern(regexp = "humana|juridica") private String persona = "humana";
    @Size(max = 100) private String nombre;
    @Size(max = 100) private String apellido;
    @Size(max = 150) private String razonSocial;
    @Pattern(regexp = "[0-9]{7,13}|", message = "El documento debe contener entre 7 y 13 dígitos.") private String documento;
    @Pattern(regexp = "[0-9]{11}|", message = "El CUIT debe contener 11 dígitos.") private String cuit;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @PastOrPresent private LocalDate fechaNacimiento;
    @Size(max = 60) private String genero;
    @Size(max = 100) private String rubro;
    @NotBlank @Size(max = 250) private String direccion;
    @NotBlank @Email @Size(max = 254) private String email;
    @NotBlank @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
    private String password;
    @NotBlank private String confirmPassword;
    @Valid @Size(max = 10) private List<ContactForm> contacts = new ArrayList<>(List.of(new ContactForm()));
    @Min(0) private int defaultContact;

    @AssertTrue(message = "Completá nombre y apellido, o razón social para una persona jurídica.")
    public boolean isNameComplete() {
        return "juridica".equals(persona) ? present(razonSocial) : present(nombre) && present(apellido);
    }
    @AssertTrue(message = "Ingresá el documento del donante (DNI o CUIT según corresponda).")
    public boolean isDocumentComplete() {
        return !"DONANTE".equals(role) || ("juridica".equals(persona) ? present(cuit) : present(documento));
    }
    @AssertTrue(message = "Ingresá una fecha de nacimiento válida.")
    public boolean isBirthDateComplete() {
        return "juridica".equals(persona) || fechaNacimiento != null;
    }
    @AssertTrue(message = "Las contraseñas no coinciden.")
    public boolean isPasswordConfirmed() { return password != null && password.equals(confirmPassword); }
    @AssertTrue(message = "La contraseña supera los 72 bytes admitidos por el algoritmo de hash.")
    public boolean isPasswordWithinByteLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
    @AssertTrue(message = "Seleccioná un contacto predeterminado válido.")
    public boolean isDefaultContactValid() { return contacts != null && defaultContact < contacts.size(); }
    private static boolean present(String value) { return value != null && !value.isBlank(); }
    public String displayName() { return "juridica".equals(persona) ? razonSocial.trim() : (nombre.trim() + " " + apellido.trim()); }
    public void erasePasswords() { password = null; confirmPassword = null; }

    public String getRole() { return role; } public void setRole(String v) { role = v; }
    public String getPersona() { return persona; } public void setPersona(String v) { persona = v; }
    public String getNombre() { return nombre; } public void setNombre(String v) { nombre = v; }
    public String getApellido() { return apellido; } public void setApellido(String v) { apellido = v; }
    public String getRazonSocial() { return razonSocial; } public void setRazonSocial(String v) { razonSocial = v; }
    public String getDocumento() { return documento; } public void setDocumento(String v) { documento = v; }
    public String getCuit() { return cuit; } public void setCuit(String v) { cuit = v; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; } public void setFechaNacimiento(LocalDate v) { fechaNacimiento = v; }
    public String getGenero() { return genero; } public void setGenero(String v) { genero = v; }
    public String getRubro() { return rubro; } public void setRubro(String v) { rubro = v; }
    public String getDireccion() { return direccion; } public void setDireccion(String v) { direccion = v; }
    public String getEmail() { return email; } public void setEmail(String v) { email = v; }
    public String getPassword() { return password; } public void setPassword(String v) { password = v; }
    public String getConfirmPassword() { return confirmPassword; } public void setConfirmPassword(String v) { confirmPassword = v; }
    public List<ContactForm> getContacts() { return contacts; } public void setContacts(List<ContactForm> v) { contacts = v; }
    public int getDefaultContact() { return defaultContact; } public void setDefaultContact(int v) { defaultContact = v; }

    public static class ContactForm {
        @NotNull @Pattern(regexp = "EMAIL|TELEFONO|WHATSAPP") private String tipo = "EMAIL";
        @Size(max = 254) private String detalle;
        @AssertTrue(message = "Ingresá un email de contacto válido.")
        public boolean isEmailValid() {
            return !"EMAIL".equals(tipo) || detalle == null || detalle.isBlank()
                    || detalle.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
        }
        public String getTipo() { return tipo; } public void setTipo(String v) { tipo = v; }
        public String getDetalle() { return detalle; } public void setDetalle(String v) { detalle = v; }
    }
}
