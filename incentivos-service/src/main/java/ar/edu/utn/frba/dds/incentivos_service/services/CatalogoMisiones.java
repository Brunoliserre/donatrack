package ar.edu.utn.frba.dds.incentivos_service.services;

import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.GeneradorImagenSimple;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.Insignia;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias.PublicadorSimple;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.integracionDonaciones.CategoriaDonante;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.Mision;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionCompletitud;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionDonacionesExitosas;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionHabilDonador;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.MisionRacha;
import ar.edu.utn.frba.dds.incentivos_service.models.entities.misiones.ProgresoMision;
import ar.edu.utn.frba.dds.incentivos_service.repositories.MisionRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Catalogo de misiones/insignias de la app. Antes se armaba entero en memoria en
 * cada boot; ahora se siembra una unica vez en la base (si ya existe, se reusa lo
 * persistido) para no duplicar filas en cada reinicio del servicio.
 */
@Component
public class CatalogoMisiones {

    private final MisionRepository misionRepository;
    private List<Mision> misiones;

    public CatalogoMisiones(MisionRepository misionRepository) {
        this.misionRepository = misionRepository;
    }

    @PostConstruct
    public void inicializar() {
        List<Mision> existentes = misionRepository.findAll();
        if (!existentes.isEmpty()) {
            this.misiones = existentes;
            return;
        }
        this.misiones = sembrarCatalogo();
    }

    private List<Mision> sembrarCatalogo() {
        Mision racha = new MisionRacha("Racha sostenida", 3, 4, CategoriaDonante.TRANSFORMADOR,
                insignia("Constancia", "Donaste durante 3 meses consecutivos"), null);
        Mision diversidad = new MisionCompletitud("Donante diverso", 3, 3, CategoriaDonante.SOSTENEDOR,
                insignia("Diversidad", "Donaste en 3 categorias distintas"), racha);
        Mision generosidad = new MisionHabilDonador("Donacion generosa", 5, 2, CategoriaDonante.SOSTENEDOR,
                insignia("Multiple", "Realizaste una donacion de mas de 5 articulos"), diversidad);
        Mision primeraExitosa = new MisionDonacionesExitosas("Primera donacion exitosa", 1, 1, CategoriaDonante.COLABORADOR,
                insignia("Primer aporte", "Completaste tu primera donacion exitosa"), generosidad);

        // El cascade PERSIST/MERGE de Mision.siguiente/insigniaAsociada guarda toda la cadena
        // de un saque al guardar la primera mision.
        misionRepository.save(primeraExitosa);

        return List.of(primeraExitosa, generosidad, diversidad, racha);
    }

    /** Progresos iniciales para un donante nuevo: solo la primera mision esta desbloqueada. */
    public List<ProgresoMision> crearProgresoInicial() {
        return misiones.stream()
                .map(mision -> new ProgresoMision(mision, 0, mision.getOrdenSecuencial() == 1, false, null))
                .toList();
    }

    private Insignia insignia(String nombre, String textoDescriptivo) {
        return new Insignia(nombre, textoDescriptivo, "insignia-default.png", new GeneradorImagenSimple(), new PublicadorSimple());
    }
}
