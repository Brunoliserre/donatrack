package ar.edu.utn.frba.dds.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class LogisticaDtos {
    private static final java.util.Set<String> RESUELTAS = java.util.Set.of("ENTREGADA", "NO_RECIBIDA", "NO_SATISFACTORIA");
    private LogisticaDtos() { }
    @JsonIgnoreProperties(ignoreUnknown = true)
    /** {@code claveDispositivo} solo viene en la respuesta que acaba de generar la clave del GPS. */
    public record Camion(String id, String patente, Double capacidadVolumen, Double altura, Double capacidadCarga,
                         String identificadorGps, Boolean gpsConClave, String claveDispositivo) {
        public boolean tieneGps() { return identificadorGps != null && !identificadorGps.isBlank(); }
        public boolean conClave() { return Boolean.TRUE.equals(gpsConClave); }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Entrega { private final String id; private final String codigoEntrega; private final String donacionId; private final String entidadBeneficiariaId; private final String entidadBeneficiariaNombre; private final String direccionDestino; private final String estado; private final LocalDate fechaProgramada; private final LocalDateTime fechaHoraEntrega; private final String motivoDeIncidencia; private final List<Foto> fotos; @java.beans.ConstructorProperties({"id", "codigoEntrega", "donacionId", "entidadBeneficiariaId", "entidadBeneficiariaNombre", "direccionDestino", "estado", "fechaProgramada", "fechaHoraEntrega", "motivoDeIncidencia", "fotos"}) @JsonCreator public Entrega(String id, String codigoEntrega, String donacionId, String entidadBeneficiariaId, String entidadBeneficiariaNombre, String direccionDestino, String estado, LocalDate fechaProgramada, LocalDateTime fechaHoraEntrega, String motivoDeIncidencia, List<Foto> fotos) { this.id = id; this.codigoEntrega = codigoEntrega; this.donacionId = donacionId; this.entidadBeneficiariaId = entidadBeneficiariaId; this.entidadBeneficiariaNombre = entidadBeneficiariaNombre; this.direccionDestino = direccionDestino; this.estado = estado; this.fechaProgramada = fechaProgramada; this.fechaHoraEntrega = fechaHoraEntrega; this.motivoDeIncidencia = motivoDeIncidencia; this.fotos = fotos == null ? List.of() : List.copyOf(fotos); } public String id() { return id; } public String codigoEntrega() { return codigoEntrega; } public String donacionId() { return donacionId; } public String entidadBeneficiariaId() { return entidadBeneficiariaId; } public String entidadBeneficiariaNombre() { return entidadBeneficiariaNombre; } public String direccionDestino() { return direccionDestino; } public String estado() { return estado; } public LocalDate fechaProgramada() { return fechaProgramada; } public LocalDateTime fechaHoraEntrega() { return fechaHoraEntrega; } public String motivoDeIncidencia() { return motivoDeIncidencia; } public List<Foto> fotos() { return fotos; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Destino { private final Integer orden; private final List<Entrega> entregas;
        @java.beans.ConstructorProperties({"orden", "entregas"}) @JsonCreator public Destino(Integer orden, List<Entrega> entregas) { this.orden = orden; this.entregas = entregas == null ? List.of() : List.copyOf(entregas); }
        public Integer orden() { return orden; } public List<Entrega> entregas() { return entregas; }
        /** Todas sus entregas quedaron entregadas o informadas como no recibidas. */
        public boolean resuelto() { return !entregas.isEmpty() && entregas.stream().allMatch(e -> RESUELTAS.contains(e.estado())); }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Ruta { private final String id; private final String camionId; private final String estado; private final LocalDate fechaOperativa; private final List<Destino> destinos; private final String identificadorChofer; private final LocalDateTime fechaHoraInicio; private final LocalDateTime fechaHoraFin;
        @java.beans.ConstructorProperties({"id", "camionId", "estado", "fechaOperativa", "destinos", "identificadorChofer", "fechaHoraInicio", "fechaHoraFin"}) @JsonCreator public Ruta(String id, String camionId, String estado, LocalDate fechaOperativa, List<Destino> destinos, String identificadorChofer, LocalDateTime fechaHoraInicio, LocalDateTime fechaHoraFin) { this.id = id; this.camionId = camionId; this.estado = estado; this.fechaOperativa = fechaOperativa; this.destinos = destinos == null ? List.of() : List.copyOf(destinos); this.identificadorChofer = identificadorChofer; this.fechaHoraInicio = fechaHoraInicio; this.fechaHoraFin = fechaHoraFin; }
        public String id() { return id; } public String camionId() { return camionId; } public String estado() { return estado; } public LocalDate fechaOperativa() { return fechaOperativa; } public List<Destino> destinos() { return destinos; }
        public String identificadorChofer() { return identificadorChofer; } public LocalDateTime fechaHoraInicio() { return fechaHoraInicio; } public LocalDateTime fechaHoraFin() { return fechaHoraFin; }
        public int cantidadEntregas() { return destinos.stream().mapToInt(d -> d.entregas().size()).sum(); }
        public boolean planificada() { return "PLANIFICADA".equals(estado); }
        public boolean enCurso() { return "INICIADA".equals(estado); }
        /** El primer destino con entregas sin resolver: adonde va el camión ahora. */
        public Destino proximoDestino() { return enCurso() ? destinos.stream().filter(d -> !d.resuelto()).findFirst().orElse(null) : null; }
    }
    /** Chofer de la flota y el camión que maneja (patente null si no tiene uno asignado). */
    public record Chofer(Long id, String nombre, String email, String camionId, String patenteCamion) { }
    /** Resultado de "Planificar ahora": cuántas donaciones y camiones se mandaron al planificador. */
    public record PlanificacionPedida(int donaciones, int camiones, int sinUbicacion, List<String> requestIds) { }
    /** Respuesta del alta de un chofer: la contraseña temporal solo viene acá. */
    public record NuevoChofer(Long choferId, String email, String passwordTemporal) { }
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
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Foto { private final String id; private final String contentType; private final Long tamanioBytes; private final LocalDateTime cargadaEn; private final Boolean publicada;
        @java.beans.ConstructorProperties({"id", "contentType", "tamanioBytes", "cargadaEn", "publicada"}) @JsonCreator public Foto(String id, String contentType, Long tamanioBytes, LocalDateTime cargadaEn, Boolean publicada) { this.id = id; this.contentType = contentType; this.tamanioBytes = tamanioBytes; this.cargadaEn = cargadaEn; this.publicada = publicada; }
        public String id() { return id; } public String contentType() { return contentType; } public Long tamanioBytes() { return tamanioBytes; } public LocalDateTime cargadaEn() { return cargadaEn; } public Boolean publicada() { return publicada; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class GaleriaItem { private final String fotoId; private final String entidad; private final LocalDateTime fechaEntrega;
        @java.beans.ConstructorProperties({"fotoId", "entidad", "fechaEntrega"}) @JsonCreator public GaleriaItem(String fotoId, String entidad, LocalDateTime fechaEntrega) { this.fotoId = fotoId; this.entidad = entidad; this.fechaEntrega = fechaEntrega; }
        public String fotoId() { return fotoId; } public String entidad() { return entidad; } public LocalDateTime fechaEntrega() { return fechaEntrega; }
    }
}
