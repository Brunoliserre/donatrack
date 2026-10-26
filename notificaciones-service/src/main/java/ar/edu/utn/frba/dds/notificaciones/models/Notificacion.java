package ar.edu.utn.frba.dds.notificaciones.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

@Entity
@Table(name = "Notificaciones")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notificacion_id")
    private Long id;

    private String destinatario;
    private String mensaje;

    // Como texto y no como ENUM de MySQL: un tipo nuevo no entraría en una columna ENUM ya creada, y ddl-auto=update
    // no la modifica (ver ColumnasEnumComoTexto, que convierte las de las bases existentes).
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tipo_evento", length = 40)
    private TipoEvento tipoEvento;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "tipo_medio", length = 20)
    private TipoMedio tipoMedio;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private EstadoNotificacion estado;

    @Column(name = "fecha_creacion")
    private LocalDate fechaCreacion;

    @Column(name = "fecha_envio")
    private LocalDate fechaEnvio;

    @Column(name = "usuario_id")
    private String usuarioId;

    private boolean leida;

    protected Notificacion() {}

    public Notificacion(String destinatario, String mensaje, TipoEvento tipoEvento, TipoMedio tipoMedio) {
        this.destinatario = destinatario;
        this.mensaje = mensaje;
        this.tipoEvento = tipoEvento;
        this.tipoMedio = tipoMedio;
        this.estado = EstadoNotificacion.PENDIENTE;
        this.fechaCreacion = LocalDate.now();
    }

    public void marcarCompletada() {
        this.estado = EstadoNotificacion.COMPLETADA;
        this.fechaEnvio = LocalDate.now();
    }

    public void paraUsuario(String usuarioId) { this.usuarioId = usuarioId; }

    public void marcarLeida() { this.leida = true; }

    public String getUsuarioId()          { return usuarioId; }
    public boolean isLeida()              { return leida; }

    public String getDestinatario()       { return destinatario; }
    public String getMensaje()            { return mensaje; }
    public TipoEvento getTipoEvento()     { return tipoEvento; }
    public TipoMedio getTipoMedio()       { return tipoMedio; }
    public EstadoNotificacion getEstado() { return estado; }
    public LocalDate getFechaCreacion()   { return fechaCreacion; }
    public LocalDate getFechaEnvio()      { return fechaEnvio; }
    public Long getId()                   { return id; }
}
