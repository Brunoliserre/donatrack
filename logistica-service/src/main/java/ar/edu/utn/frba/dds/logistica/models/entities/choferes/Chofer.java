package ar.edu.utn.frba.dds.logistica.models.entities.choferes;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Chofer de la flota. Maneja siempre el mismo camión (puede no tener uno asignado todavía). El id es numérico
 * porque es el business_id de su cuenta en el auth-service, como los de donantes y entidades.
 */
@Document(collection = "choferes")
public class Chofer {

    @Id
    private Long id;
    private String nombre;
    private String email;
    private String camionId;

    public boolean manejaCamion(String camionId) {
        return this.camionId != null && this.camionId.equals(camionId);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCamionId() { return camionId; }
    public void setCamionId(String camionId) { this.camionId = camionId; }
}
