package ar.edu.utn.frba.dds.web.dto;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonCreator;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Proyecciones del contrato REST; no son entidades persistentes. */
public final class DonacionesDtos {
    private DonacionesDtos() { }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Categoria { private final String nombre; @java.beans.ConstructorProperties({"nombre"}) @JsonCreator public Categoria(String nombre) { this.nombre = nombre; } public String nombre() { return nombre; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Subcategoria { private final Long id; private final String nombre; private final Categoria categoria; @java.beans.ConstructorProperties({"id", "nombre", "categoria"}) @JsonCreator public Subcategoria(Long id, String nombre, Categoria categoria) { this.id = id; this.nombre = nombre; this.categoria = categoria; } public Long id() { return id; } public String nombre() { return nombre; } public Categoria categoria() { return categoria; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Bien { private final String descripcion; private final Integer cantidad; private final Subcategoria subcategoria; private final String foto; @java.beans.ConstructorProperties({"descripcion", "cantidad", "subcategoria", "foto"}) @JsonCreator public Bien(String descripcion, Integer cantidad, Subcategoria subcategoria, String foto) { this.descripcion = descripcion; this.cantidad = cantidad; this.subcategoria = subcategoria; this.foto = foto; } public String descripcion() { return descripcion; } public Integer cantidad() { return cantidad; } public Subcategoria subcategoria() { return subcategoria; } public String foto() { return foto; } }
    @JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY,
            getterVisibility = JsonAutoDetect.Visibility.NONE,
            isGetterVisibility = JsonAutoDetect.Visibility.NONE)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Donante { private final Long id; private final String nombreRazonSocial; private final String tipoDonante; private final String tipoDocumento; private final Long documento; @java.beans.ConstructorProperties({"id", "nombreRazonSocial", "tipoDonante", "tipoDocumento", "documento"}) @JsonCreator public Donante(Long id, String nombreRazonSocial, String tipoDonante, String tipoDocumento, Long documento) { this.id = id; this.nombreRazonSocial = nombreRazonSocial; this.tipoDonante = tipoDonante; this.tipoDocumento = tipoDocumento; this.documento = documento; } public Long id() { return id; } public String nombreRazonSocial() { return nombreRazonSocial; } public String tipoDonante() { return tipoDonante; } public String tipoDocumento() { return tipoDocumento; } public Long documento() { return documento; } }
    @JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY,
            getterVisibility = JsonAutoDetect.Visibility.NONE,
            isGetterVisibility = JsonAutoDetect.Visibility.NONE)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class DonanteSelectorPage { private final List<Donante> donantes; private final boolean hayMas; @java.beans.ConstructorProperties({"donantes", "hayMas"}) @JsonCreator public DonanteSelectorPage(List<Donante> donantes, boolean hayMas) { this.donantes = donantes == null ? List.of() : List.copyOf(donantes); this.hayMas = hayMas; } public List<Donante> donantes() { return donantes; } public boolean hayMas() { return hayMas; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Estado { private final String tipo; @java.beans.ConstructorProperties({"tipo"}) @JsonCreator public Estado(String tipo) { this.tipo = tipo; } public String tipo() { return tipo; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Donacion {
        private final Long id; private final Donante donante; private final Bien primerBien; private final Subcategoria subcategoria; private final Integer cantidad; private final Estado estado; private final String entidadBeneficiariaDestino; private final LocalDate fechaDeAsignacion; private final List<Cambio> historialEstados;
        @java.beans.ConstructorProperties({"id", "donante", "primerBien", "subcategoria", "cantidad", "estado", "entidadBeneficiariaDestino", "fechaDeAsignacion", "historialEstados"}) @JsonCreator public Donacion(Long id, Donante donante, Bien primerBien, Subcategoria subcategoria, Integer cantidad, Estado estado, String entidadBeneficiariaDestino, LocalDate fechaDeAsignacion, List<Cambio> historialEstados) { this.id = id; this.donante = donante; this.primerBien = primerBien; this.subcategoria = subcategoria; this.cantidad = cantidad; this.estado = estado; this.entidadBeneficiariaDestino = entidadBeneficiariaDestino; this.fechaDeAsignacion = fechaDeAsignacion; this.historialEstados = historialEstados == null ? List.of() : List.copyOf(historialEstados); }
        public Long id() { return id; } public Donante donante() { return donante; } public Bien primerBien() { return primerBien; } public Subcategoria subcategoria() { return subcategoria; } public Integer cantidad() { return cantidad; } public Estado estado() { return estado; } public String entidadBeneficiariaDestino() { return entidadBeneficiariaDestino; } public LocalDate fechaDeAsignacion() { return fechaDeAsignacion; } public List<Cambio> historialEstados() { return historialEstados; }
        /**
         * Las acciones de "Cambiar estado" que el estado actual admite (mismas transiciones que las clases Estado* de
         * donaciones). En depósito no hay ninguna además de vencerla: para avanzar se asigna a una beneficiaria.
         */
        public List<Accion> accionesDisponibles() {
            String tipo = estado == null ? "" : String.valueOf(estado.tipo());
            return switch (tipo) {
                case "EN_DEPOSITO" -> List.of(Accion.VENCIDA);
                // "Lista para entregar" no se ofrece: la pone logística al planificar la ruta. Marcarla a mano la
                // sacaba de la planificación (solo toma las asignadas) y no había forma de volver atrás.
                case "ASIGNACION_REALIZADA" -> List.of(Accion.FALLIDA, Accion.VENCIDA);
                case "LISTO_PARA_ENTREGAR" -> List.of(Accion.TRASLADO, Accion.FALLIDA, Accion.VENCIDA);
                case "EN_TRASLADO" -> List.of(Accion.ENTREGA, Accion.FALLIDA);
                default -> List.of();
            };
        }
        public boolean enDeposito() { return estado != null && "EN_DEPOSITO".equals(estado.tipo()); }
        public boolean esperandoRuta() { return estado != null && "ASIGNACION_REALIZADA".equals(estado.tipo()); }
    }
    /** Acción de cambio de estado: el valor es el que acepta /admin/donaciones/{id}/estado. */
    public record Accion(String valor, String etiqueta) {
        public static final Accion TRASLADO = new Accion("iniciar-traslado", "Iniciar traslado");
        public static final Accion ENTREGA = new Accion("confirmar-entrega", "Confirmar entrega");
        public static final Accion FALLIDA = new Accion("reportar-entrega-fallida", "Entrega fallida");
        public static final Accion VENCIDA = new Accion("marcar-vencida", "Marcar vencida");
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Cambio { private final LocalDate fecha; private final String estadoAnterior; private final String estadoNuevo; private final String justificacion; @java.beans.ConstructorProperties({"fecha", "estadoAnterior", "estadoNuevo", "justificacion"}) @JsonCreator public Cambio(LocalDate fecha, String estadoAnterior, String estadoNuevo, String justificacion) { this.fecha = fecha; this.estadoAnterior = estadoAnterior; this.estadoNuevo = estadoNuevo; this.justificacion = justificacion; } public LocalDate fecha() { return fecha; } public String estadoAnterior() { return estadoAnterior; } public String estadoNuevo() { return estadoNuevo; } public String justificacion() { return justificacion; } }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Necesidad { private final Long id; private final String descripcion; private final int cantidadRequerida; private final Subcategoria subcategoria; private final Integer duracionDiasPeriodo; private final LocalDate fechaInicioPeriodo; private final LocalDate fechaInicioPeriodoVigente; private final Boolean satisfecha; private final Integer cantidadRecibida; private final Integer cantidadPendiente; private final Long entidadBeneficiariaId; private final String entidadBeneficiariaNombre; @java.beans.ConstructorProperties({"id", "descripcion", "cantidadRequerida", "subcategoria", "duracionDiasPeriodo", "fechaInicioPeriodo", "fechaInicioPeriodoVigente", "satisfecha", "cantidadRecibida", "cantidadPendiente", "entidadBeneficiariaId", "entidadBeneficiariaNombre"}) @JsonCreator public Necesidad(Long id, String descripcion, int cantidadRequerida, Subcategoria subcategoria, Integer duracionDiasPeriodo, LocalDate fechaInicioPeriodo, LocalDate fechaInicioPeriodoVigente, Boolean satisfecha, Integer cantidadRecibida, Integer cantidadPendiente, Long entidadBeneficiariaId, String entidadBeneficiariaNombre) { this.entidadBeneficiariaId = entidadBeneficiariaId; this.entidadBeneficiariaNombre = entidadBeneficiariaNombre; this.id = id; this.descripcion = descripcion; this.cantidadRequerida = cantidadRequerida; this.subcategoria = subcategoria; this.duracionDiasPeriodo = duracionDiasPeriodo; this.fechaInicioPeriodo = fechaInicioPeriodo; this.fechaInicioPeriodoVigente = fechaInicioPeriodoVigente; this.satisfecha = satisfecha; this.cantidadRecibida = cantidadRecibida; this.cantidadPendiente = cantidadPendiente; } public Long id() { return id; } public String descripcion() { return descripcion; } public int cantidadRequerida() { return cantidadRequerida; } public Subcategoria subcategoria() { return subcategoria; } public Integer duracionDiasPeriodo() { return duracionDiasPeriodo; } public LocalDate fechaInicioPeriodo() { return fechaInicioPeriodo; } public LocalDate fechaInicioPeriodoVigente() { return fechaInicioPeriodoVigente; } public LocalDate inicioPeriodoMostrar() { return fechaInicioPeriodoVigente != null ? fechaInicioPeriodoVigente : fechaInicioPeriodo; }
        /** Sin el dato (API anterior) se la considera abierta: mejor mostrar de más que esconder una necesidad real. */
        public boolean abierta() { return !Boolean.TRUE.equals(satisfecha); }
        public int recibida() { return cantidadRecibida == null ? 0 : cantidadRecibida; }
        public int pendiente() { return cantidadPendiente == null ? cantidadRequerida : cantidadPendiente; }
        public int porcentaje() { return cantidadRequerida <= 0 ? 100 : Math.min(100, recibida() * 100 / cantidadRequerida); }
        public Long entidadBeneficiariaId() { return entidadBeneficiariaId; } public String entidadBeneficiariaNombre() { return entidadBeneficiariaNombre; }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Entidad { private final Long id; private final String razonSocial; private final String direccion; private final List<Necesidad> necesidades;
        @java.beans.ConstructorProperties({"id", "razonSocial", "direccion", "necesidades"}) @JsonCreator public Entidad(Long id, String razonSocial, String direccion, List<Necesidad> necesidades) { this.id = id; this.razonSocial = razonSocial; this.direccion = direccion; this.necesidades = necesidades == null ? List.of() : List.copyOf(necesidades); }
        public Long id() { return id; } public String razonSocial() { return razonSocial; } public String direccion() { return direccion; } public List<Necesidad> necesidades() { return necesidades; }
        public List<Necesidad> necesidadesAbiertas() { return necesidades.stream().filter(Necesidad::abierta).toList(); }
        public long necesidadesCubiertas() { return necesidades.stream().filter(n -> !n.abierta()).count(); }
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Resultado { private final Necesidad necesidad; private final double score; private final int posicion; @java.beans.ConstructorProperties({"necesidad", "score", "posicion"}) @JsonCreator public Resultado(Necesidad necesidad, double score, int posicion) { this.necesidad = necesidad; this.score = score; this.posicion = posicion; } public Necesidad necesidad() { return necesidad; } public double score() { return score; } public int posicion() { return posicion; }
        /** El puntaje del matchmaking (0 a 1) como porcentaje de compatibilidad. */
        public long compatibilidad() { return Math.round(Math.max(0, Math.min(1, score)) * 100); } }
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
    public static final class Landing { private final Long donacionesEntregadas; private final Long bienesDistribuidos; private final Long donantesRegistrados; private final Boolean fechasIncompletas; private final List<EntregaReciente> recientes; private final List<PuntoMapa> mapa;
        @java.beans.ConstructorProperties({"donacionesEntregadas", "bienesDistribuidos", "donantesRegistrados", "fechasIncompletas", "recientes", "mapa"}) @JsonCreator public Landing(Long donacionesEntregadas, Long bienesDistribuidos, Long donantesRegistrados, Boolean fechasIncompletas, List<EntregaReciente> recientes, List<PuntoMapa> mapa) { this.donacionesEntregadas = donacionesEntregadas; this.bienesDistribuidos = bienesDistribuidos; this.donantesRegistrados = donantesRegistrados; this.fechasIncompletas = fechasIncompletas; this.recientes = recientes == null ? List.of() : List.copyOf(recientes); this.mapa = mapa == null ? List.of() : List.copyOf(mapa); }
        public Long donacionesEntregadas() { return donacionesEntregadas; } public Long bienesDistribuidos() { return bienesDistribuidos; } public Long donantesRegistrados() { return donantesRegistrados; } public Boolean fechasIncompletas() { return fechasIncompletas; } public List<EntregaReciente> recientes() { return recientes; } public List<PuntoMapa> mapa() { return mapa; }
    }
    /** Una entidad que confirmó entregas, con su ubicación, para el mapa público de la landing. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PuntoMapa(String entidad, String direccion, Double latitud, Double longitud, Long donaciones,
                            Long bienes, List<String> categorias, LocalDate ultimaEntrega) {
        public PuntoMapa { categorias = categorias == null ? List.of() : List.copyOf(categorias); }
    }
    @JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY,
            getterVisibility = JsonAutoDetect.Visibility.NONE,
            isGetterVisibility = JsonAutoDetect.Visibility.NONE)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class ImportacionDonantes { private final int procesados; private final int creados; private final int actualizados; private final int omitidos; private final List<String> errores;
        @java.beans.ConstructorProperties({"procesados", "creados", "actualizados", "omitidos", "errores"}) @JsonCreator public ImportacionDonantes(int procesados, int creados, int actualizados, int omitidos, List<String> errores) { this.procesados = procesados; this.creados = creados; this.actualizados = actualizados; this.omitidos = omitidos; this.errores = errores == null ? List.of() : List.copyOf(errores); }
        public int procesados() { return procesados; } public int creados() { return creados; } public int actualizados() { return actualizados; } public int omitidos() { return omitidos; } public List<String> errores() { return errores; }
    }
    @JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY,
            getterVisibility = JsonAutoDetect.Visibility.NONE,
            isGetterVisibility = JsonAutoDetect.Visibility.NONE)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class ImportJob { private final UUID id; private final String estado; private final String nombreArchivo; private final int totalFilas; private final int filasLeidas; private final ImportacionDonantes resultado; private final String error;
        @java.beans.ConstructorProperties({"id", "estado", "nombreArchivo", "totalFilas", "filasLeidas", "resultado", "error"}) @JsonCreator public ImportJob(UUID id, String estado, String nombreArchivo, int totalFilas, int filasLeidas, ImportacionDonantes resultado, String error) { this.id = id; this.estado = estado; this.nombreArchivo = nombreArchivo; this.totalFilas = totalFilas; this.filasLeidas = filasLeidas; this.resultado = resultado; this.error = error; }
        public UUID id() { return id; } public String estado() { return estado; } public String nombreArchivo() { return nombreArchivo; } public int totalFilas() { return totalFilas; } public int filasLeidas() { return filasLeidas; } public ImportacionDonantes resultado() { return resultado; } public String error() { return error; }
    }
    /** Catálogo de categorías (GET /categorias de donaciones), para sugerir lo que ya existe en los formularios. */
    public record CategoriaCatalogo(String nombre, boolean sabeEstado, List<SubcategoriaCatalogo> subcategorias) {
        public CategoriaCatalogo { subcategorias = subcategorias == null ? List.of() : List.copyOf(subcategorias); }
    }
    public record SubcategoriaCatalogo(String nombre, boolean esPerecedera) { }
}
