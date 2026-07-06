package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Administrador;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDonante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import ar.edu.utn.frba.dds.donaciones.repositories.*;
import ar.edu.utn.frba.dds.donaciones.services.AdministradorService;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.NotificacionesClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AdministradorServiceTest {

    private AdministradorService service;
    private AdministradorRepository administradorRepo;
    private DonanteRepository donanteRepo;
    private DonacionRepository donacionRepo;
    private EntidadBeneficiariaRepository entidadRepo;
    private NecesidadRepository necesidadRepo;
    private Subcategoria subcategoriaRopa;

    @BeforeEach
    void setUp() {
        administradorRepo = new AdministradorRepository();
        donanteRepo = new DonanteRepository();
        donacionRepo = new DonacionRepository();
        entidadRepo = new EntidadBeneficiariaRepository();
        necesidadRepo = new NecesidadRepository();
        NotificacionesClient notificacionesClient = new NotificacionesClient("http://localhost:8082");

        DonacionService donacionService = new DonacionService(donacionRepo, donanteRepo, notificacionesClient);
        service = new AdministradorService(administradorRepo, donanteRepo, donacionService);

        Categoria vestimenta = new Categoria("Vestimenta", true);
        subcategoriaRopa = new Subcategoria("Ropa", vestimenta, false);
    }

    // --- CRUD Administrador ---

    @Test
    void registraAdministradorConId() {
        Administrador admin = new Administrador("admin1");
        Administrador guardado = service.registrar(admin);
        assertNotNull(guardado.getId());
        assertEquals("admin1", guardado.getNombreUsuario());
    }

    @Test
    void buscaAdministradorPorId() {
        Administrador admin = service.registrar(new Administrador("admin1"));
        Administrador encontrado = service.buscarPorId(admin.getId());
        assertEquals(admin.getId(), encontrado.getId());
    }

    @Test
    void listaTodosLosAdministradores() {
        service.registrar(new Administrador("admin1"));
        service.registrar(new Administrador("admin2"));
        assertEquals(2, service.listarTodos().size());
    }

    @Test
    void actualizaAdministrador() {
        Administrador admin = service.registrar(new Administrador("admin1"));
        Administrador datos = new Administrador("admin_actualizado");
        Administrador actualizado = service.actualizar(admin.getId(), datos);
        assertEquals("admin_actualizado", actualizado.getNombreUsuario());
    }

    @Test
    void eliminaAdministrador() {
        Administrador admin = service.registrar(new Administrador("admin1"));
        service.eliminar(admin.getId());
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorId(admin.getId()));
    }

    @Test
    void buscarAdministradorInexistenteLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorId(999L));
    }

    // --- Operaciones de administrador ---

    @Test
    void registrarDonanteLoAgregaAlRepo() {
        Donante donante = new Donante("Juan", 12345678L, TipoDocumento.DNI, TipoDonante.HUMANO);
        service.registrarDonante(donante);
        assertNotNull(donante.getId());
        assertEquals(1, donanteRepo.listarTodos().size());
    }

    @Test
    void marcarDonacionVencidaCambiaEstado() {
        Donante donante = new Donante("Juan", 12345678L, TipoDocumento.DNI, TipoDonante.HUMANO);
        donanteRepo.guardar(donante);

        Donacion donacion = new Donacion(List.of(
            new BienUsable("Campera", "foto", subcategoriaRopa, 2, new UnidadMedida("unidad"), false)
        ));
        donacion.setDonante(donante);
        donacionRepo.guardar(donacion);

        Donacion vencida = service.marcarDonacionVencida(donacion.getId(), "productos vencidos");
        assertEquals(EstadosDonacion.VENCIDA, vencida.getEstado().getTipo());
    }

    @Test
    void cargaDonacionViaAdministrador() {
        Donante donante = new Donante("Juan", 12345678L, TipoDocumento.DNI, TipoDonante.HUMANO);
        donanteRepo.guardar(donante);

        ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion carga =
            new ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion(
                "test",
                List.of(new BienUsable("Campera", "foto", subcategoriaRopa, 3, new UnidadMedida("unidad"), false))
            );

        List<Donacion> resultado = service.registrarCargaDonacion(donante.getId(), carga);
        assertFalse(resultado.isEmpty());
        assertEquals(1, donacionRepo.listarTodas().size());
    }
}
