package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.Necesidad;
import ar.edu.utn.frba.dds.donaciones.repositories.DonacionRepository;
import ar.edu.utn.frba.dds.donaciones.repositories.NecesidadRepository;
import java.util.List;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

@Controller
@Transactional(readOnly = true)
public class DonacionesGraphqlController {

    private final DonacionRepository donacionRepository;
    private final NecesidadRepository necesidadRepository;

    public DonacionesGraphqlController(DonacionRepository donacionRepository,
                                       NecesidadRepository necesidadRepository) {
        this.donacionRepository = donacionRepository;
        this.necesidadRepository = necesidadRepository;
    }

    @QueryMapping
    public List<Donacion> donaciones(@Argument String estado,
                                     @Argument Boolean esPerecedera,
                                     @Argument Integer cantidadMinima,
                                     @Argument String subcategoria) {
        return donacionRepository.findAll().stream()
                .filter(d -> estado == null || (d.getEstado() != null
                        && d.getEstado().getTipo().name().equalsIgnoreCase(estado)))
                .filter(d -> esPerecedera == null || d.esPerecedera() == esPerecedera)
                .filter(d -> cantidadMinima == null || d.getCantidad() >= cantidadMinima)
                .filter(d -> subcategoria == null || (d.getSubcategoria() != null
                        && d.getSubcategoria().getNombre() != null
                        && d.getSubcategoria().getNombre().toLowerCase().contains(subcategoria.toLowerCase())))
                .toList();
    }

    @QueryMapping
    public Donacion donacionPorId(@Argument Long id) {
        return donacionRepository.findById(id).orElse(null);
    }

    @QueryMapping
    public List<Necesidad> necesidades(@Argument Boolean satisfecha,
                                       @Argument String subcategoria,
                                       @Argument String entidadBeneficiaria) {
        return necesidadRepository.findAll().stream()
                .filter(n -> satisfecha == null || n.fueSatisfecha() == satisfecha)
                .filter(n -> subcategoria == null || (n.getSubcategoria() != null
                        && n.getSubcategoria().getNombre() != null
                        && n.getSubcategoria().getNombre().toLowerCase().contains(subcategoria.toLowerCase())))
                .filter(n -> entidadBeneficiaria == null || (n.getEntidadBeneficiariaNombre() != null
                        && n.getEntidadBeneficiariaNombre().toLowerCase().contains(entidadBeneficiaria.toLowerCase())))
                .toList();
    }

    @QueryMapping
    public Necesidad necesidadPorId(@Argument Long id) {
        return necesidadRepository.findById(id).orElse(null);
    }

    @SchemaMapping(typeName = "Donacion", field = "estado")
    public String estado(Donacion donacion) {
        return donacion.getEstado() != null ? donacion.getEstado().getTipo().name() : null;
    }

    @SchemaMapping(typeName = "Donacion", field = "fechaDeAsignacion")
    public String fechaDeAsignacion(Donacion donacion) {
        return donacion.getFechaDeAsignacion() != null ? donacion.getFechaDeAsignacion().toString() : null;
    }

    @SchemaMapping(typeName = "Donacion", field = "cantidad")
    public int cantidad(Donacion donacion) {
        try {
            return donacion.getCantidad();
        } catch (Exception e) {
            return 0;
        }
    }

    @SchemaMapping(typeName = "Donacion", field = "subcategoria")
    public Subcategoria subcategoria(Donacion donacion) {
        try {
            return donacion.getSubcategoria();
        } catch (Exception e) {
            return null;
        }
    }

    @SchemaMapping(typeName = "Subcategoria", field = "esPerecedera")
    public boolean subcategoriaEsPerecedera(Subcategoria subcategoria) {
        return subcategoria.esPerecedera();
    }

    @SchemaMapping(typeName = "DonanteResumen", field = "tipoDonante")
    public String tipoDonante(Donante donante) {
        return donante.getTipoDonante() != null ? donante.getTipoDonante().name() : null;
    }

    @SchemaMapping(typeName = "DonanteResumen", field = "email")
    public String emailDonante(Donante donante) {
        return donante.obtenerEmail();
    }

    @SchemaMapping(typeName = "Necesidad", field = "cantidadRecibida")
    public int cantidadRecibida(Necesidad necesidad) {
        return necesidad.cantidadRecibida();
    }

    @SchemaMapping(typeName = "Necesidad", field = "satisfecha")
    public boolean satisfecha(Necesidad necesidad) {
        return necesidad.fueSatisfecha();
    }
}
