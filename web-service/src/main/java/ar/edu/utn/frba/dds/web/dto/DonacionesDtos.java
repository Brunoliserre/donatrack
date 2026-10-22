package ar.edu.utn.frba.dds.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDate;
import java.util.List;

/** Proyecciones del contrato REST; no son entidades persistentes. */
public final class DonacionesDtos {
    private DonacionesDtos() { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Categoria { private final String nombre; @java.beans.ConstructorProperties({"nombre"}) @JsonCreator public Categoria(String nombre) { this.nombre = nombre; } public String nombre() { return nombre; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Subcategoria { private final Long id; private final String nombre; private final Categoria categoria; @java.beans.ConstructorProperties({"id", "nombre", "categoria"}) @JsonCreator public Subcategoria(Long id, String nombre, Categoria categoria) { this.id = id; this.nombre = nombre; this.categoria = categoria; } public Long id() { return id; } public String nombre() { return nombre; } public Categoria categoria() { return categoria; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Bien { private final String descripcion; private final Integer cantidad; private final Subcategoria subcategoria; @java.beans.ConstructorProperties({"descripcion", "cantidad", "subcategoria"}) @JsonCreator public Bien(String descripcion, Integer cantidad, Subcategoria subcategoria) { this.descripcion = descripcion; this.cantidad = cantidad; this.subcategoria = subcategoria; } public String descripcion() { return descripcion; } public Integer cantidad() { return cantidad; } public Subcategoria subcategoria() { return subcategoria; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Donante { private final Long id; private final String nombreRazonSocial; private final String tipoDonante; @java.beans.ConstructorProperties({"id", "nombreRazonSocial", "tipoDonante"}) @JsonCreator public Donante(Long id, String nombreRazonSocial, String tipoDonante) { this.id = id; this.nombreRazonSocial = nombreRazonSocial; this.tipoDonante = tipoDonante; } public Long id() { return id; } public String nombreRazonSocial() { return nombreRazonSocial; } public String tipoDonante() { return tipoDonante; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Estado { private final String tipo; @java.beans.ConstructorProperties({"tipo"}) @JsonCreator public Estado(String tipo) { this.tipo = tipo; } public String tipo() { return tipo; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Donacion {
        private final Long id; private final Donante donante; private final Bien primerBien; private final Subcategoria subcategoria; private final Integer cantidad; private final Estado estado; private final String entidadBeneficiariaDestino; private final LocalDate fechaDeAsignacion; private final List<Cambio> historialEstados;
        @java.beans.ConstructorProperties({"id", "donante", "primerBien", "subcategoria", "cantidad", "estado", "entidadBeneficiariaDestino", "fechaDeAsignacion", "historialEstados"}) @JsonCreator public Donacion(Long id, Donante donante, Bien primerBien, Subcategoria subcategoria, Integer cantidad, Estado estado, String entidadBeneficiariaDestino, LocalDate fechaDeAsignacion, List<Cambio> historialEstados) { this.id = id; this.donante = donante; this.primerBien = primerBien; this.subcategoria = subcategoria; this.cantidad = cantidad; this.estado = estado; this.entidadBeneficiariaDestino = entidadBeneficiariaDestino; this.fechaDeAsignacion = fechaDeAsignacion; this.historialEstados = historialEstados == null ? List.of() : List.copyOf(historialEstados); }
        public Long id() { return id; } public Donante donante() { return donante; } public Bien primerBien() { return primerBien; } public Subcategoria subcategoria() { return subcategoria; } public Integer cantidad() { return cantidad; } public Estado estado() { return estado; } public String entidadBeneficiariaDestino() { return entidadBeneficiariaDestino; } public LocalDate fechaDeAsignacion() { return fechaDeAsignacion; } public List<Cambio> historialEstados() { return historialEstados; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Cambio { private final LocalDate fecha; private final String estadoAnterior; private final String estadoNuevo; private final String justificacion; @java.beans.ConstructorProperties({"fecha", "estadoAnterior", "estadoNuevo", "justificacion"}) @JsonCreator public Cambio(LocalDate fecha, String estadoAnterior, String estadoNuevo, String justificacion) { this.fecha = fecha; this.estadoAnterior = estadoAnterior; this.estadoNuevo = estadoNuevo; this.justificacion = justificacion; } public LocalDate fecha() { return fecha; } public String estadoAnterior() { return estadoAnterior; } public String estadoNuevo() { return estadoNuevo; } public String justificacion() { return justificacion; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Necesidad { private final Long id; private final String descripcion; private final int cantidadRequerida; private final Subcategoria subcategoria; private final Integer duracionDiasPeriodo; private final LocalDate fechaInicioPeriodo; @java.beans.ConstructorProperties({"id", "descripcion", "cantidadRequerida", "subcategoria", "duracionDiasPeriodo", "fechaInicioPeriodo"}) @JsonCreator public Necesidad(Long id, String descripcion, int cantidadRequerida, Subcategoria subcategoria, Integer duracionDiasPeriodo, LocalDate fechaInicioPeriodo) { this.id = id; this.descripcion = descripcion; this.cantidadRequerida = cantidadRequerida; this.subcategoria = subcategoria; this.duracionDiasPeriodo = duracionDiasPeriodo; this.fechaInicioPeriodo = fechaInicioPeriodo; } public Long id() { return id; } public String descripcion() { return descripcion; } public int cantidadRequerida() { return cantidadRequerida; } public Subcategoria subcategoria() { return subcategoria; } public Integer duracionDiasPeriodo() { return duracionDiasPeriodo; } public LocalDate fechaInicioPeriodo() { return fechaInicioPeriodo; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Entidad { private final Long id; private final String razonSocial; private final String direccion; private final List<Necesidad> necesidades;
        @java.beans.ConstructorProperties({"id", "razonSocial", "direccion", "necesidades"}) @JsonCreator public Entidad(Long id, String razonSocial, String direccion, List<Necesidad> necesidades) { this.id = id; this.razonSocial = razonSocial; this.direccion = direccion; this.necesidades = necesidades == null ? List.of() : List.copyOf(necesidades); }
        public Long id() { return id; } public String razonSocial() { return razonSocial; } public String direccion() { return direccion; } public List<Necesidad> necesidades() { return necesidades; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Resultado { private final Necesidad necesidad; private final double score; private final int posicion; @java.beans.ConstructorProperties({"necesidad", "score", "posicion"}) @JsonCreator public Resultado(Necesidad necesidad, double score, int posicion) { this.necesidad = necesidad; this.score = score; this.posicion = posicion; } public Necesidad necesidad() { return necesidad; } public double score() { return score; } public int posicion() { return posicion; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Ranking { private final List<Resultado> resultados;
        @java.beans.ConstructorProperties({"resultados"}) @JsonCreator public Ranking(List<Resultado> resultados) { this.resultados = resultados == null ? List.of() : List.copyOf(resultados); }
        public List<Resultado> resultados() { return resultados; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class EntregaReciente { private final String descripcion; private final String categoria; private final String destino; private final LocalDate fecha;
        @java.beans.ConstructorProperties({"descripcion", "categoria", "destino", "fecha"}) @JsonCreator public EntregaReciente(String descripcion, String categoria, String destino, LocalDate fecha) { this.descripcion = descripcion; this.categoria = categoria; this.destino = destino; this.fecha = fecha; }
        public String descripcion() { return descripcion; } public String categoria() { return categoria; } public String destino() { return destino; } public LocalDate fecha() { return fecha; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Landing { private final Long donacionesEntregadas; private final Long bienesDistribuidos; private final Long donantesRegistrados; private final Boolean fechasIncompletas; private final List<EntregaReciente> recientes;
        @java.beans.ConstructorProperties({"donacionesEntregadas", "bienesDistribuidos", "donantesRegistrados", "fechasIncompletas", "recientes"}) @JsonCreator public Landing(Long donacionesEntregadas, Long bienesDistribuidos, Long donantesRegistrados, Boolean fechasIncompletas, List<EntregaReciente> recientes) { this.donacionesEntregadas = donacionesEntregadas; this.bienesDistribuidos = bienesDistribuidos; this.donantesRegistrados = donantesRegistrados; this.fechasIncompletas = fechasIncompletas; this.recientes = recientes == null ? List.of() : List.copyOf(recientes); }
        public Long donacionesEntregadas() { return donacionesEntregadas; } public Long bienesDistribuidos() { return bienesDistribuidos; } public Long donantesRegistrados() { return donantesRegistrados; } public Boolean fechasIncompletas() { return fechasIncompletas; } public List<EntregaReciente> recientes() { return recientes; }
    }
}
