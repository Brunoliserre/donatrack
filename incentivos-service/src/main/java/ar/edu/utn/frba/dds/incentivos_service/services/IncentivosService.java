package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.integracion.donaciones.DonacionesClient;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.InsigniaObtenida;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.PerfilIncentivosDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.ResumenDonacion;
import ar.edu.utn.frba.dds.incentivos_service.repositories.PerfilIncentivosDonanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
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

    public IncentivosService(DonacionesClient donacionesClient, CatalogoMisiones catalogoMisiones,
                             PerfilIncentivosDonanteRepository perfilRepository) {
        this.donacionesClient = donacionesClient;
        this.catalogoMisiones = catalogoMisiones;
        this.perfilRepository = perfilRepository;
    }

    /**
     * Recalcula el perfil desde las donaciones (la fuente de verdad) y lo fusiona con el guardado: lo que no sale de
     * las donaciones (posición en el ranking, visibilidad y difusión de cada insignia) se conserva. Recién después se
     * difunden las insignias nuevas, así cada una se publica una sola vez aunque el perfil se recalcule muchas.
     */
    @Transactional
    public PerfilIncentivosDonante obtenerPerfil(Long donanteId) {
        Optional<PerfilIncentivosDonante> guardado = perfilRepository.findByDonanteId(donanteId);
        PerfilIncentivosDonante perfil = new PerfilIncentivosDonante(
                donanteId,
                nombreDe(donanteId, guardado),
                catalogoMisiones.crearProgresoInicial()
        );

        // Primero las fechadas, en orden; al final las que todavía no tienen fecha (siguen en el depósito).
        donacionesClient.obtenerDonacionesDeDonante(donanteId).stream()
                .map(ResumenDonacion::crearDesde)
                .sorted(Comparator.comparing(ResumenDonacion::getFecha, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(perfil::actualizarConDonacion);
        perfil.refrescarProgreso(YearMonth.now());

        guardado.ifPresent(perfil::conservarDe);
        perfil.publicarInsigniasPendientes(LocalDate.now());
        return perfilRepository.save(perfil);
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
