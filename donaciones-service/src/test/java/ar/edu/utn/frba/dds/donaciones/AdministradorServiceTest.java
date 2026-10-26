package ar.edu.utn.frba.dds.donaciones;

import ar.edu.utn.frba.dds.donaciones.config.ServiceTokenInterceptor;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Administrador;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.CargaDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.EstadosDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.BienUsable;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDonante;
import ar.edu.utn.frba.dds.donaciones.repositories.*;
import ar.edu.utn.frba.dds.donaciones.services.AdministradorService;
import ar.edu.utn.frba.dds.donaciones.services.DonacionService;
import ar.edu.utn.frba.dds.donaciones.services.ImportadorDonantesCSV;
import ar.edu.utn.frba.dds.donaciones.services.NotificacionesClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Los repositorios ahora son interfaces de Spring Data JPA (no clases instanciables
 * con "new"), asi que se mockean con fakes respaldados por un Map en memoria -
 * misma logica que tenian las clases en memoria que reemplazaron.
 */
public class AdministradorServiceTest {

    private AdministradorService service;
    private AdministradorRepository administradorRepo;
    private DonanteRepository donanteRepo;
    private DonacionRepository donacionRepo;
    private Subcategoria subcategoriaRopa;
    private NotificacionesClient notificaciones;
    private ar.edu.utn.frba.dds.donaciones.services.CuentasClient cuentas;

    @BeforeEach
    void setUp() {
        Map<Long, Administrador> administradores = new HashMap<>();
        AtomicLong administradorCounter = new AtomicLong();
        administradorRepo = mock(AdministradorRepository.class);
        when(administradorRepo.guardar(any())).thenAnswer(inv -> {
            Administrador a = inv.getArgument(0);
            if (a.getId() == null) a.setId(administradorCounter.incrementAndGet());
            administradores.put(a.getId(), a);
            return a;
        });
        when(administradorRepo.buscarPorId(anyLong())).thenAnswer(inv -> java.util.Optional.ofNullable(administradores.get((Long) inv.getArgument(0))));
        when(administradorRepo.listarTodos()).thenAnswer(inv -> List.copyOf(administradores.values()));
        org.mockito.Mockito.doAnswer(inv -> administradores.remove((Long) inv.getArgument(0))).when(administradorRepo).eliminar(anyLong());

        Map<Long, Donante> donantes = new HashMap<>();
        AtomicLong donanteCounter = new AtomicLong();
        donanteRepo = mock(DonanteRepository.class);
        when(donanteRepo.guardar(any())).thenAnswer(inv -> {
            Donante d = inv.getArgument(0);
            if (d.getId() == null) d.setId(donanteCounter.incrementAndGet());
            donantes.put(d.getId(), d);
            return d;
        });
        when(donanteRepo.buscarPorId(anyLong())).thenAnswer(inv -> java.util.Optional.ofNullable(donantes.get((Long) inv.getArgument(0))));
        when(donanteRepo.listarTodos()).thenAnswer(inv -> List.copyOf(donantes.values()));

        Map<Long, Donacion> donaciones = new HashMap<>();
        AtomicLong donacionCounter = new AtomicLong();
        donacionRepo = mock(DonacionRepository.class);
        when(donacionRepo.guardar(any())).thenAnswer(inv -> {
            Donacion d = inv.getArgument(0);
            if (d.getId() == null) d.setId(donacionCounter.incrementAndGet());
            donaciones.put(d.getId(), d);
            return d;
        });
        when(donacionRepo.buscarPorId(anyLong())).thenAnswer(inv -> java.util.Optional.ofNullable(donaciones.get((Long) inv.getArgument(0))));
        when(donacionRepo.listarTodas()).thenAnswer(inv -> List.copyOf(donaciones.values()));

        CargaDonacionRepository cargaDonacionRepo = mock(CargaDonacionRepository.class);
        when(cargaDonacionRepo.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        NotificacionesClient notificacionesClient = new NotificacionesClient("http://localhost:8082",
                new ServiceTokenInterceptor(mock(OAuth2AuthorizedClientManager.class)));
        ImportadorDonantesCSV importadorDonantesCSV = mock(ImportadorDonantesCSV.class);

        // Catálogo vacío: cada subcategoría nueva se "guarda" y se devuelve tal cual.
        var subcategorias = mock(ar.edu.utn.frba.dds.donaciones.repositories.SubcategoriaRepository.class);
        var categorias = mock(ar.edu.utn.frba.dds.donaciones.repositories.CategoriaRepository.class);
        when(subcategorias.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(categorias.save(any())).thenAnswer(inv -> inv.getArgument(0));
        DonacionService donacionService = new DonacionService(donacionRepo, donanteRepo, cargaDonacionRepo, notificacionesClient,
                new ar.edu.utn.frba.dds.donaciones.services.CatalogoService(subcategorias, categorias));
        notificaciones = mock(NotificacionesClient.class);
        cuentas = mock(ar.edu.utn.frba.dds.donaciones.services.CuentasClient.class);
        service = new AdministradorService(administradorRepo, donanteRepo, donacionService, importadorDonantesCSV,
                notificaciones, cuentas);

        Categoria vestimenta = new Categoria("Vestimenta", true);
        subcategoriaRopa = new Subcategoria("Ropa", vestimenta, false);
    }

    // --- Alta de donantes en el depósito ---

    private Donante donanteDelDeposito() {
        return new Donante("Ana Pérez", 30111222L,
                ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento.DNI,
                ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDonante.HUMANO);
    }

    @Test
    @DisplayName("registrar un donante en el depósito le crea la cuenta y le manda la bienvenida con el link de primer ingreso")
    void registrarDonanteEnviaBienvenida() {
        Donante donante = donanteDelDeposito();
        donante.agregarMedioContacto(new ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto(
                ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto.TELEFONO, "1144445555"));
        donante.agregarMedioContacto(new ar.edu.utn.frba.dds.donaciones.models.entities.donantes.MedioContacto(
                ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoContacto.EMAIL, "ana@example.org"));
        when(cuentas.invitar(donante, "ana@example.org")).thenReturn("http://localhost:8085/auth/primer-ingreso?token=t");

        service.registrarDonante(donante);

        org.mockito.Mockito.verify(notificaciones)
                .enviarBienvenida(donante, "http://localhost:8085/auth/primer-ingreso?token=t");
    }

    @Test
    @DisplayName("un donante del depósito sin correo no recibe cuenta ni bienvenida")
    void registrarDonanteSinCorreo() {
        Donante donante = donanteDelDeposito();

        service.registrarDonante(donante);

        org.mockito.Mockito.verifyNoInteractions(cuentas, notificaciones);
    }

    // --- CRUD Administrador ---

    @Test
    @DisplayName("registrar un administrador le asigna un id")
    void registraAdministradorConId() {
        Administrador admin = new Administrador("admin1");
        Administrador guardado = service.registrar(admin);
        assertNotNull(guardado.getId());
        assertEquals("admin1", guardado.getNombreUsuario());
    }

    @Test
    @DisplayName("se puede buscar un administrador por id")
    void buscaAdministradorPorId() {
        Administrador admin = service.registrar(new Administrador("admin1"));
        Administrador encontrado = service.buscarPorId(admin.getId());
        assertEquals(admin.getId(), encontrado.getId());
    }

    @Test
    @DisplayName("listarTodos devuelve todos los administradores registrados")
    void listaTodosLosAdministradores() {
        service.registrar(new Administrador("admin1"));
        service.registrar(new Administrador("admin2"));
        assertEquals(2, service.listarTodos().size());
    }

    @Test
    @DisplayName("actualizar un administrador cambia su nombre de usuario")
    void actualizaAdministrador() {
        Administrador admin = service.registrar(new Administrador("admin1"));
        Administrador datos = new Administrador("admin_actualizado");
        Administrador actualizado = service.actualizar(admin.getId(), datos);
        assertEquals("admin_actualizado", actualizado.getNombreUsuario());
    }

    @Test
    @DisplayName("eliminar un administrador hace que ya no se lo pueda encontrar")
    void eliminaAdministrador() {
        Administrador admin = service.registrar(new Administrador("admin1"));
        service.eliminar(admin.getId());
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorId(admin.getId()));
    }

    @Test
    @DisplayName("buscar un administrador inexistente lanza una excepcion")
    void buscarAdministradorInexistenteLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> service.buscarPorId(999L));
    }

    // --- Operaciones de administrador ---

    @Test
    @DisplayName("registrar un donante desde el administrador lo persiste en el repositorio")
    void registrarDonanteLoAgregaAlRepo() {
        Donante donante = new Donante("Juan", 12345678L, TipoDocumento.DNI, TipoDonante.HUMANO);
        service.registrarDonante(donante);
        assertNotNull(donante.getId());
        assertEquals(1, donanteRepo.listarTodos().size());
    }

    @Test
    @DisplayName("el administrador puede marcar una donacion como vencida")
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
    @DisplayName("el administrador puede registrar una carga de donacion para un donante")
    void cargaDonacionViaAdministrador() {
        Donante donante = new Donante("Juan", 12345678L, TipoDocumento.DNI, TipoDonante.HUMANO);
        donanteRepo.guardar(donante);

        CargaDonacion carga = new CargaDonacion(
            "test",
            List.of(new BienUsable("Campera", "foto", subcategoriaRopa, 3, new UnidadMedida("unidad"), false))
        );

        List<Donacion> resultado = service.registrarCargaDonacion(donante.getId(), carga);
        assertFalse(resultado.isEmpty());
        assertEquals(1, donacionRepo.listarTodas().size());
    }
}
