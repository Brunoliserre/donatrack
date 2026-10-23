package ar.edu.utn.frba.dds.donaciones.repositories;

import ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorDto;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DonanteRepository extends RepositorioBase<Donante, Long> {

    @Query("SELECT new ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorDto(d.id, d.nombreRazonSocial, d.tipoDonante, d.tipoDocumento, d.documento) "
            + "FROM Donante d WHERE LOWER(d.nombreRazonSocial) LIKE LOWER(CONCAT('%', :texto, '%')) "
            + "ORDER BY d.nombreRazonSocial, d.id")
    Slice<DonanteSelectorDto> buscarParaSelectorPorNombre(@Param("texto") String texto, Pageable pageable);

    @Query("SELECT DISTINCT new ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorDto(d.id, d.nombreRazonSocial, d.tipoDonante, d.tipoDocumento, d.documento) "
            + "FROM Donante d JOIN d.mediosContactos m WHERE m.tipo = :tipoContacto "
            + "AND LOWER(m.detalle) LIKE LOWER(CONCAT('%', :texto, '%')) ORDER BY d.nombreRazonSocial, d.id")
    Slice<DonanteSelectorDto> buscarParaSelectorPorEmail(@Param("texto") String texto,
                                                          @Param("tipoContacto") TipoContacto tipoContacto,
                                                          Pageable pageable);

    @Query("SELECT new ar.edu.utn.frba.dds.donaciones.dto.DonanteSelectorDto(d.id, d.nombreRazonSocial, d.tipoDonante, d.tipoDocumento, d.documento) "
            + "FROM Donante d WHERE d.documento = :documento ORDER BY d.nombreRazonSocial, d.id")
    Slice<DonanteSelectorDto> buscarParaSelectorPorDocumento(@Param("documento") long documento, Pageable pageable);

    @Query("SELECT DISTINCT d FROM Donante d JOIN d.mediosContactos m WHERE m.tipo = :tipo AND m.detalle = :email")
    List<Donante> buscarTodosPorEmail(@Param("email") String email, @Param("tipo") TipoContacto tipo);

    @Query("SELECT m.detalle AS email, d AS donante FROM Donante d JOIN d.mediosContactos m "
            + "WHERE m.tipo = :tipo AND m.detalle IN :emails ORDER BY d.id")
    List<DonantePorEmail> buscarDonantesPorEmails(@Param("emails") Collection<String> emails,
                                                  @Param("tipo") TipoContacto tipo);

    default Optional<Donante> buscarPorEmail(String email) {
        return buscarTodosPorEmail(email, TipoContacto.EMAIL).stream().findFirst();
    }
}
