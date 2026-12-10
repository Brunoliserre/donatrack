package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.integracion.notificaciones.NotificacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.DonacionExternaDTO;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Arma el perfil de incentivos de un donante pidiendo su historial de donaciones
 * al Servicio de Donaciones via {@link DonacionesClient} y reproduciendolo sobre
 * un perfil nuevo. El perfil recalculado se guarda (upsert por donanteId) para que
 * quede persistido en la base; sigue siendo un recalculo completo en cada consulta,
 * no una actualizacion incremental por evento - eso queda pendiente de revisar mas
 * adelante, igual que la persistencia del ranking de matchmaking en donaciones-service.
 */
@Service
public class IncentivosService {

    private final DonacionesClient donacionesClient;
    private final CatalogoMisiones catalogoMisiones;
    private final PerfilIncentivosDonanteRepository perfilRepository;
    private final NotificacionesClient notificaciones;

    public IncentivosService(DonacionesClient donacionesClient, CatalogoMisiones catalogoMisiones,
                             PerfilIncentivosDonanteRepository perfilRepository, NotificacionesClient notificaciones) {
        this.donacionesClient = donacionesClient;
        this.catalogoMisiones = catalogoMisiones;
        this.perfilRepository = perfilRepository;
        this.notificaciones = notificaciones;
    }

    /**
     * Recalcula el perfil desde las donaciones (la fuente de verdad) y lo fusiona con el guardado: lo que no sale de
     * las donaciones (posición en el ranking, visibilidad y difusión de cada insignia) se conserva. Recién después se
     * difunden las insignias nuevas, así cada una se publica una sola vez aunque el perfil se recalcule muchas.
     */
    @Transactional
    public PerfilIncentivosDonante obtenerPerfil(Long donanteId) {
        Optional<PerfilIncentivosDonante> guardado = perfilRepository.findByDonanteId(donanteId);
        List<DonacionExternaDTO> donaciones = donacionesClient.obtenerDonacionesDeDonante(donanteId);
        return recalcularYGuardar(donanteId, nombreDe(donanteId, guardado), donaciones, guardado);
    }

    /**
     * Recalcula y guarda el perfil usando donaciones ya obtenidas en lote (sin llamadas HTTP adicionales).
     */
    @Transactional
    public PerfilIncentivosDonante obtenerPerfilConDonaciones(Long donanteId, String nombreConocido,
                                                              List<DonacionExternaDTO> donaciones) {
        Optional<PerfilIncentivosDonante> guardado = perfilRepository.findByDonanteId(donanteId);
        String nombre = (nombreConocido != null && !nombreConocido.isBlank())
                ? nombreConocido
                : guardado.map(PerfilIncentivosDonante::getNombreUsuario).orElse("donante-" + donanteId);
        return recalcularYGuardar(donanteId, nombre, donaciones, guardado);
    }

    /**
     * Recalcula el perfil en memoria desde las donaciones sin persistir en BD ni publicar insignias/notificaciones.
     * Usado por consultas de solo lectura como el ranking mensual.
     */
    public PerfilIncentivosDonante calcularPerfil(Long donanteId, String nombreConocido,
                                                  List<DonacionExternaDTO> donaciones,
                                                  Optional<PerfilIncentivosDonante> guardado) {
        String nombre = (nombreConocido != null && !nombreConocido.isBlank())
                ? nombreConocido
                : guardado.map(PerfilIncentivosDonante::getNombreUsuario).orElse("donante-" + donanteId);
        PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(
                donanteId,
                nombre,
                catalogoMisiones.crearProgresoInicial()
        );

        // Primero las fechadas, en orden; al final las que todavía no tienen fecha (siguen en el depósito).
        donaciones.stream()
                .map(ResumenDonacion::crearDesde)
                .sorted(Comparator.comparing(ResumenDonacion::getFecha, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(perfil::actualizarConDonacion);
        perfil.refrescarProgreso(YearMonth.now());
        guardado.ifPresent(perfil::conservarDe);
        return perfil;
    }

    private PerfilIncentivosDonante recalcularYGuardar(Long donanteId, String nombre,
                                                       List<DonacionExternaDTO> donaciones,
                                                       Optional<PerfilIncentivosDonante> guardado) {
        PerfilIncentivosDonante perfil = calcularPerfil(donanteId, nombre, donaciones, guardado);
        perfil.publicarInsigniasPendientes(LocalDate.now());
        guardado.ifPresent(anterior -> avisarLogrosNuevos(anterior, perfil));
        return perfilRepository.save(perfil);
    }

    /**
     * Avisa al donante lo que logró desde el último perfil guardado: cada insignia nueva (una misión cumplida) y el
     * cambio de categoría. El primer cálculo de un perfil no avisa nada: es el punto de partida, no un logro nuevo.
     */
    private void avisarLogrosNuevos(PerfilIncentivosDonante anterior, PerfilIncentivosDonante actual) {
        List<String> insigniasNuevas = actual.getInsigniasObtenidas().stream()
                .map(i -> i.getInsignia() == null ? null : i.getInsignia().getNombre())
                .filter(nombre -> nombre != null && anterior.getInsigniasObtenidas().stream()
                        .noneMatch(previa -> previa.getInsignia() != null && nombre.equals(previa.getInsignia().getNombre())))
                .toList();
        boolean nuevaCategoria = actual.getCategoriaActual() != anterior.getCategoriaActual();
        if (insigniasNuevas.isEmpty() && !nuevaCategoria) return;

        var contacto = donacionesClient.obtenerContacto(actual.getDonanteId());
        for (String insignia : insigniasNuevas) {
            notificaciones.notificar("MISION_CUMPLIDA", actual.getDonanteId(), contacto,
                    "¡Cumpliste una misión en DonaTrack y obtuviste la insignia \"" + insignia + "\"!");
        }
        if (nuevaCategoria) {
            notificaciones.notificar("CAMBIO_CATEGORIA", actual.getDonanteId(), contacto,
                    "¡Subiste de categoría en DonaTrack! Ahora sos " + nombreCategoria(actual) + ".");
        }
    }

    private static String nombreCategoria(PerfilIncentivosDonante perfil) {
        String nombre = perfil.getCategoriaActual().name().toLowerCase();
        return Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1);
    }

    /**
     * Muestra u oculta en el perfil una insignia que el donante ya obtuvo ({@code insigniaId} es la del catálogo).
     * Vacío si no la obtuvo.
     */
    @Transactional
    public Optional<InsigniaObtenida> cambiarVisibilidad(Long donanteId, Long insigniaId, boolean visible) {
        PerfilIncentivosDonante perfil = obtenerPerfil(donanteId);
        Optional<InsigniaObtenida> obtenida = perfil.getInsigniasObtenidas().stream()
                .filter(i -> i.getInsignia() != null && insigniaId.equals(i.getInsignia().getId()))
                .findFirst();
        obtenida.ifPresent(i -> {
            if (visible) i.hacerVisible(); else i.ocultar();
            perfilRepository.save(perfil);
        });
        return obtenida;
    }

    /** El nombre real del donante; si donaciones no responde, el que ya tenía guardado. */
    private String nombreDe(Long donanteId, Optional<PerfilIncentivosDonante> guardado) {
        try {
            String nombre = donacionesClient.obtenerNombreDonante(donanteId);
            if (nombre != null && !nombre.isBlank()) return nombre;
        } catch (RuntimeException ignorada) {
            // se usa el guardado
        }
        return guardado.map(PerfilIncentivosDonante::getNombreUsuario).orElse("donante-" + donanteId);
    }
}
