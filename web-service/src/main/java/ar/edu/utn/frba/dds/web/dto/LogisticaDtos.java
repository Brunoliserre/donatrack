package ar.edu.utn.frba.dds.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class LogisticaDtos {
    private LogisticaDtos() { }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Camion { private final String id; private final String patente; private final Double capacidadVolumen; private final Double altura; private final Double capacidadCarga; @java.beans.ConstructorProperties({"id", "patente", "capacidadVolumen", "altura", "capacidadCarga"}) @JsonCreator public Camion(String id, String patente, Double capacidadVolumen, Double altura, Double capacidadCarga) { this.id = id; this.patente = patente; this.capacidadVolumen = capacidadVolumen; this.altura = altura; this.capacidadCarga = capacidadCarga; } public String id() { return id; } public String patente() { return patente; } public Double capacidadVolumen() { return capacidadVolumen; } public Double altura() { return altura; } public Double capacidadCarga() { return capacidadCarga; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Entrega { private final String id; private final String codigoEntrega; private final String donacionId; private final String entidadBeneficiariaId; private final String entidadBeneficiariaNombre; private final String direccionDestino; private final String estado; private final LocalDate fechaProgramada; private final LocalDateTime fechaHoraEntrega; private final String motivoDeIncidencia; @java.beans.ConstructorProperties({"id", "codigoEntrega", "donacionId", "entidadBeneficiariaId", "entidadBeneficiariaNombre", "direccionDestino", "estado", "fechaProgramada", "fechaHoraEntrega", "motivoDeIncidencia"}) @JsonCreator public Entrega(String id, String codigoEntrega, String donacionId, String entidadBeneficiariaId, String entidadBeneficiariaNombre, String direccionDestino, String estado, LocalDate fechaProgramada, LocalDateTime fechaHoraEntrega, String motivoDeIncidencia) { this.id = id; this.codigoEntrega = codigoEntrega; this.donacionId = donacionId; this.entidadBeneficiariaId = entidadBeneficiariaId; this.entidadBeneficiariaNombre = entidadBeneficiariaNombre; this.direccionDestino = direccionDestino; this.estado = estado; this.fechaProgramada = fechaProgramada; this.fechaHoraEntrega = fechaHoraEntrega; this.motivoDeIncidencia = motivoDeIncidencia; } public String id() { return id; } public String codigoEntrega() { return codigoEntrega; } public String donacionId() { return donacionId; } public String entidadBeneficiariaId() { return entidadBeneficiariaId; } public String entidadBeneficiariaNombre() { return entidadBeneficiariaNombre; } public String direccionDestino() { return direccionDestino; } public String estado() { return estado; } public LocalDate fechaProgramada() { return fechaProgramada; } public LocalDateTime fechaHoraEntrega() { return fechaHoraEntrega; } public String motivoDeIncidencia() { return motivoDeIncidencia; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Destino { private final List<Entrega> entregas;
        @java.beans.ConstructorProperties({"entregas"}) @JsonCreator public Destino(List<Entrega> entregas) { this.entregas = entregas == null ? List.of() : List.copyOf(entregas); }
        public List<Entrega> entregas() { return entregas; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Ruta { private final String id; private final String camionId; private final String estado; private final LocalDate fechaOperativa; private final List<Destino> destinos;
        @java.beans.ConstructorProperties({"id", "camionId", "estado", "fechaOperativa", "destinos"}) @JsonCreator public Ruta(String id, String camionId, String estado, LocalDate fechaOperativa, List<Destino> destinos) { this.id = id; this.camionId = camionId; this.estado = estado; this.fechaOperativa = fechaOperativa; this.destinos = destinos == null ? List.of() : List.copyOf(destinos); }
        public String id() { return id; } public String camionId() { return camionId; } public String estado() { return estado; } public LocalDate fechaOperativa() { return fechaOperativa; } public List<Destino> destinos() { return destinos; }
    }
    /** Última posición reportada por el camión de una ruta. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Ubicacion { private final Double latitud; private final Double longitud; private final Double velocidadKmH; private final LocalDateTime fechaHora;
        @java.beans.ConstructorProperties({"latitud", "longitud", "velocidadKmH", "fechaHora"}) @JsonCreator public Ubicacion(Double latitud, Double longitud, Double velocidadKmH, LocalDateTime fechaHora) { this.latitud = latitud; this.longitud = longitud; this.velocidadKmH = velocidadKmH; this.fechaHora = fechaHora; }
        public Double latitud() { return latitud; } public Double longitud() { return longitud; } public Double velocidadKmH() { return velocidadKmH; } public LocalDateTime fechaHora() { return fechaHora; }
    }
    /** Dónde está el camión de una ruta (GET /rutas/{id}/seguimiento). La ubicación es null mientras no reportó ninguna. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class UbicacionCamion { private final String rutaId; private final String patenteCamion; private final Ubicacion ubicacion; private final Double avance;
        @java.beans.ConstructorProperties({"rutaId", "patenteCamion", "ubicacion", "avance"}) @JsonCreator public UbicacionCamion(String rutaId, String patenteCamion, Ubicacion ubicacion, Double avance) { this.rutaId = rutaId; this.patenteCamion = patenteCamion; this.ubicacion = ubicacion; this.avance = avance; }
        public String rutaId() { return rutaId; } public String patenteCamion() { return patenteCamion; } public Ubicacion ubicacion() { return ubicacion; } public Double avance() { return avance; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Landing { private final Long entidadesBeneficiadas;
        @java.beans.ConstructorProperties({"entidadesBeneficiadas"}) @JsonCreator public Landing(Long entidadesBeneficiadas) { this.entidadesBeneficiadas = entidadesBeneficiadas; }
        public Long entidadesBeneficiadas() { return entidadesBeneficiadas; }
    }
}
