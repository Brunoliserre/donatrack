package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient.InfoNotificacionDonacion;
import ar.edu.utn.frba.dds.logistica.integraciones.NotificacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.camiones.Camion;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.EstadoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.RutaService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RutaServiceTest {

    @Mock
    RutaRepository rutaRepository;
    @Mock
    DonacionesClient donacionesClient;
    @Mock
    NotificacionesClient notificacionesClient;
    @InjectMocks
    RutaService rutaService;

    private Entrega entregaConId(Long id, String codigoDonacion) {
        Entrega e = new Entrega();
        e.setId(id);
        e.setCodigoEntrega(codigoDonacion);
        e.setEstado(EstadoEntrega.PENDIENTE);
        return e;
    }

    private RutaReparto rutaConEntregas(Long rutaId, Entrega... entregas) {
        RutaReparto ruta = new RutaReparto();
        ruta.setId(rutaId);
        ruta.setEstado(EstadoRuta.PLANIFICADA);
        ruta.setCamion(new Camion());
        for (Entrega e : entregas) {
            DestinoRuta destino = new DestinoRuta();
            destino.agregarEntrega(e);
            ruta.agregarDestino(destino);
        }
        return ruta;
    }

    private InfoNotificacionDonacion infoConMedio(Long donacionId, String tipo, String detalle) {
        DonacionesClient.MedioContactoResponse medio = new DonacionesClient.MedioContactoResponse();
        medio.tipo = tipo;
        medio.detalle = detalle;
        return new InfoNotificacionDonacion(donacionId, List.of(medio), "Entidad Test");
    }

    // --- iniciarRuta ---

    @Test
    @DisplayName("iniciarRuta - llama marcarEnTraslado en donaciones-service por cada entrega de la ruta")
    void iniciarRuta_marcaEnTrasladoEnDonacionesServiceParaCadaEntrega() {
        Entrega e1 = entregaConId(1L, "don-1");
        Entrega e2 = entregaConId(2L, "don-2");
        RutaReparto ruta = rutaConEntregas(10L, e1, e2);

        when(rutaRepository.buscarPorId(10L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion(anyString())).thenReturn(null);

        rutaService.iniciarRuta(10L, "chofer-1");

        verify(donacionesClient).marcarEnTraslado("don-1");
        verify(donacionesClient).marcarEnTraslado("don-2");
    }

    @Test
    @DisplayName("iniciarRuta - envía notificación de inicio de ruta cuando el donante tiene medio de contacto")
    void iniciarRuta_notificaInicioRutaCuandoHayMedioContacto() {
        Entrega e1 = entregaConId(1L, "don-1");
        RutaReparto ruta = rutaConEntregas(10L, e1);
        InfoNotificacionDonacion info = infoConMedio(1L, "EMAIL", "donante@test.com");

        when(rutaRepository.buscarPorId(10L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-1")).thenReturn(info);

        rutaService.iniciarRuta(10L, "chofer-1");

        verify(notificacionesClient).notificarInicioRuta("donante@test.com", "EMAIL");
    }

    @Test
    @DisplayName("iniciarRuta - no envía notificación si donaciones-service no devuelve info de contacto")
    void iniciarRuta_noNotificaSiInfoNotificacionEsNull() {
        Entrega e1 = entregaConId(1L, "don-1");
        RutaReparto ruta = rutaConEntregas(10L, e1);

        when(rutaRepository.buscarPorId(10L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-1")).thenReturn(null);

        rutaService.iniciarRuta(10L, "chofer-1");

        verify(notificacionesClient, never()).notificarInicioRuta(any(), any());
    }

    @Test
    @DisplayName("iniciarRuta - cambia el estado de todas las entregas a EN_TRASLADO")
    void iniciarRuta_cambiaNombre_estadoDeEntregasAEnTraslado() {
        Entrega e1 = entregaConId(1L, "don-1");
        RutaReparto ruta = rutaConEntregas(10L, e1);

        when(rutaRepository.buscarPorId(10L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion(anyString())).thenReturn(null);

        rutaService.iniciarRuta(10L, "chofer-1");

        assertEquals(EstadoEntrega.EN_TRASLADO, e1.getEstado());
    }

    // --- confirmarRecepcion ---

    @Test
    @DisplayName("confirmarRecepcion - llama confirmarEntrega en donaciones-service")
    void confirmarRecepcion_llamaConfirmarEntregaEnDonacionesService() {
        Entrega entrega = entregaConId(5L, "don-5");
        RutaReparto ruta = rutaConEntregas(20L, entrega);

        when(rutaRepository.buscarRutaPorEntregaId(5L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.buscarEntregaPorId(5L)).thenReturn(Optional.of(entrega));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-5")).thenReturn(null);

        rutaService.confirmarRecepcion(5L);

        verify(donacionesClient).confirmarEntrega("don-5");
    }

    @Test
    @DisplayName("confirmarRecepcion - envía notificación de entrega exitosa cuando hay medio de contacto")
    void confirmarRecepcion_notificaEntregaExitosaCuandoHayMedioContacto() {
        Entrega entrega = entregaConId(5L, "don-5");
        RutaReparto ruta = rutaConEntregas(20L, entrega);
        InfoNotificacionDonacion info = infoConMedio(5L, "WHATSAPP", "+5491112345678");

        when(rutaRepository.buscarRutaPorEntregaId(5L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.buscarEntregaPorId(5L)).thenReturn(Optional.of(entrega));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-5")).thenReturn(info);

        rutaService.confirmarRecepcion(5L);

        verify(notificacionesClient).notificarEntregaExitosa(eq("+5491112345678"), eq("WHATSAPP"), any());
    }

    @Test
    @DisplayName("confirmarRecepcion - cambia el estado de la entrega a ENTREGADA")
    void confirmarRecepcion_cambiaNombre_estadoDeEntregaAEntregada() {
        Entrega entrega = entregaConId(5L, "don-5");
        RutaReparto ruta = rutaConEntregas(20L, entrega);

        when(rutaRepository.buscarRutaPorEntregaId(5L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.buscarEntregaPorId(5L)).thenReturn(Optional.of(entrega));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-5")).thenReturn(null);

        rutaService.confirmarRecepcion(5L);

        assertEquals(EstadoEntrega.ENTREGADA, entrega.getEstado());
    }

    // --- informarNoRecibida ---

    @Test
    @DisplayName("informarNoRecibida - llama reportarEntregaFallida en donaciones-service con el motivo")
    void informarNoRecibida_llamaReportarEntregaFallidaEnDonacionesService() {
        Entrega entrega = entregaConId(7L, "don-7");
        RutaReparto ruta = rutaConEntregas(30L, entrega);

        when(rutaRepository.buscarRutaPorEntregaId(7L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.buscarEntregaPorId(7L)).thenReturn(Optional.of(entrega));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-7")).thenReturn(null);

        rutaService.informarNoRecibida(7L, "nadie en domicilio");

        verify(donacionesClient).reportarEntregaFallida("don-7", "nadie en domicilio");
    }

    @Test
    @DisplayName("informarNoRecibida - envía notificación de entrega fallida cuando hay medio de contacto")
    void informarNoRecibida_notificaEntregaFallidaCuandoHayMedioContacto() {
        Entrega entrega = entregaConId(7L, "don-7");
        RutaReparto ruta = rutaConEntregas(30L, entrega);
        InfoNotificacionDonacion info = infoConMedio(7L, "EMAIL", "entidad@mail.com");

        when(rutaRepository.buscarRutaPorEntregaId(7L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.buscarEntregaPorId(7L)).thenReturn(Optional.of(entrega));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-7")).thenReturn(info);

        rutaService.informarNoRecibida(7L, "nadie en domicilio");

        verify(notificacionesClient).notificarEntregaFallida("entidad@mail.com", "EMAIL", "nadie en domicilio");
    }

    // --- registrarNoSatisfactoria ---

    @Test
    @DisplayName("registrarNoSatisfactoria - llama reportarEntregaFallida en donaciones-service con el motivo")
    void registrarNoSatisfactoria_llamaReportarEntregaFallidaEnDonacionesService() {
        Entrega entrega = entregaConId(9L, "don-9");
        RutaReparto ruta = rutaConEntregas(40L, entrega);

        when(rutaRepository.buscarRutaPorEntregaId(9L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.buscarEntregaPorId(9L)).thenReturn(Optional.of(entrega));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-9")).thenReturn(null);

        rutaService.registrarNoSatisfactoria(9L, "productos dañados");

        verify(donacionesClient).reportarEntregaFallida("don-9", "productos dañados");
    }

    @Test
    @DisplayName("registrarNoSatisfactoria - envía notificación de entrega fallida cuando hay medio de contacto")
    void registrarNoSatisfactoria_notificaEntregaFallidaCuandoHayMedioContacto() {
        Entrega entrega = entregaConId(9L, "don-9");
        RutaReparto ruta = rutaConEntregas(40L, entrega);
        InfoNotificacionDonacion info = infoConMedio(9L, "EMAIL", "entidad@mail.com");

        when(rutaRepository.buscarRutaPorEntregaId(9L)).thenReturn(Optional.of(ruta));
        when(rutaRepository.buscarEntregaPorId(9L)).thenReturn(Optional.of(entrega));
        when(rutaRepository.guardar(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-9")).thenReturn(info);

        rutaService.registrarNoSatisfactoria(9L, "productos dañados");

        verify(notificacionesClient).notificarEntregaFallida("entidad@mail.com", "EMAIL", "productos dañados");
    }
}
