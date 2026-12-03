package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient;
import ar.edu.utn.frba.dds.logistica.integraciones.DonacionesClient.InfoNotificacionDonacion;
import ar.edu.utn.frba.dds.logistica.integraciones.NotificacionesClient;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;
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

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RutaServiceTest {

    @Mock RutaRepository rutaRepository;
    @Mock DonacionesClient donacionesClient;
    @Mock NotificacionesClient notificacionesClient;
    @InjectMocks RutaService rutaService;

    private Entrega entregaConId(String id, String codigoDonacion) {
        Entrega e = new Entrega();
        e.setId(id);
        e.setCodigoEntrega(codigoDonacion);
        e.setEstado(EstadoEntrega.PENDIENTE);
        return e;
    }

    private RutaReparto rutaConEntregas(String rutaId, Entrega... entregas) {
        RutaReparto ruta = new RutaReparto();
        ruta.setId(rutaId);
        ruta.setEstado(EstadoRuta.PLANIFICADA);
        ruta.setCamionId("cam-1");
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
        return new InfoNotificacionDonacion(donacionId, 7L, List.of(medio), "Entidad Test");
    }

    private void agregarEvidencia(Entrega entrega) {
        entrega.agregarFoto(new FotoEntrega("foto-1", "evidencias/" + entrega.getId() + "/foto-1.jpg", "image/jpeg", 100));
    }

    // --- iniciarRuta ---

    @Test
    @DisplayName("iniciarRuta - llama marcarEnTraslado en donaciones-service por cada entrega")
    void iniciarRuta_marcaEnTrasladoEnDonacionesServiceParaCadaEntrega() {
        Entrega e1 = entregaConId("e-1", "don-1");
        Entrega e2 = entregaConId("e-2", "don-2");
        RutaReparto ruta = rutaConEntregas("r-10", e1, e2);

        when(rutaRepository.findById("r-10")).thenReturn(Optional.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion(anyString())).thenReturn(null);

        rutaService.iniciarRuta("r-10", "chofer-1");

        verify(donacionesClient).marcarEnTraslado("don-1");
        verify(donacionesClient).marcarEnTraslado("don-2");
    }

    @Test
    @DisplayName("iniciarRuta - envía notificación cuando hay medio de contacto")
    void iniciarRuta_notificaInicioRutaCuandoHayMedioContacto() {
        Entrega e1 = entregaConId("e-1", "don-1");
        RutaReparto ruta = rutaConEntregas("r-10", e1);
        InfoNotificacionDonacion info = infoConMedio(1L, "EMAIL", "donante@test.com");

        when(rutaRepository.findById("r-10")).thenReturn(Optional.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-1")).thenReturn(info);

        rutaService.iniciarRuta("r-10", "chofer-1");

        verify(notificacionesClient).notificarInicioRuta("donante@test.com", "EMAIL", "DONANTE:7");
        verify(notificacionesClient, never()).notificarInicioRutaEntidad(any(), any(), any());
    }

    @Test
    @DisplayName("iniciarRuta - notifica también a la entidad beneficiaria con su representante y usuarioId ENTIDAD:<id>")
    void iniciarRuta_notificaADonanteYEntidad() {
        Entrega e1 = entregaConId("e-1", "don-1");
        RutaReparto ruta = rutaConEntregas("r-10", e1);
        DonacionesClient.MedioContactoResponse medioDonante = new DonacionesClient.MedioContactoResponse();
        medioDonante.tipo = "EMAIL";
        medioDonante.detalle = "donante@test.com";
        DonacionesClient.MedioContactoResponse medioEntidad = new DonacionesClient.MedioContactoResponse();
        medioEntidad.tipo = "EMAIL";
        medioEntidad.detalle = "comedor@test.com";
        InfoNotificacionDonacion info = new InfoNotificacionDonacion(
                1L, 7L, List.of(medioDonante), "Comedor Sol", 3L, List.of(medioEntidad));

        when(rutaRepository.findById("r-10")).thenReturn(Optional.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-1")).thenReturn(info);

        rutaService.iniciarRuta("r-10", "chofer-1");

        verify(notificacionesClient).notificarInicioRuta("donante@test.com", "EMAIL", "DONANTE:7");
        verify(notificacionesClient).notificarInicioRutaEntidad("comedor@test.com", "EMAIL", "ENTIDAD:3");
    }

    @Test
    @DisplayName("iniciarRuta - no notifica si info de contacto es null")
    void iniciarRuta_noNotificaSiInfoNotificacionEsNull() {
        Entrega e1 = entregaConId("e-1", "don-1");
        RutaReparto ruta = rutaConEntregas("r-10", e1);

        when(rutaRepository.findById("r-10")).thenReturn(Optional.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-1")).thenReturn(null);

        rutaService.iniciarRuta("r-10", "chofer-1");

        verify(notificacionesClient, never()).notificarInicioRuta(any(), any(), any());
    }

    @Test
    @DisplayName("iniciarRuta - cambia estado de entregas a EN_TRASLADO")
    void iniciarRuta_cambiaEstadoDeEntregasAEnTraslado() {
        Entrega e1 = entregaConId("e-1", "don-1");
        RutaReparto ruta = rutaConEntregas("r-10", e1);

        when(rutaRepository.findById("r-10")).thenReturn(Optional.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion(anyString())).thenReturn(null);

        rutaService.iniciarRuta("r-10", "chofer-1");

        assertEquals(EstadoEntrega.EN_TRASLADO, e1.getEstado());
    }

    @Test
    @DisplayName("el aviso va por el medio predeterminado del donante y a su campanita")
    void elAvisoVaPorElMedioPredeterminado() {
        DonacionesClient.MedioContactoResponse email = new DonacionesClient.MedioContactoResponse();
        email.tipo = "EMAIL";
        email.detalle = "ana@mail.com";
        DonacionesClient.MedioContactoResponse whatsapp = new DonacionesClient.MedioContactoResponse();
        whatsapp.tipo = "WHATSAPP";
        whatsapp.detalle = "+5491112345678";
        whatsapp.esPredeterminado = true;
        InfoNotificacionDonacion info = new InfoNotificacionDonacion(5L, 7L, List.of(email, whatsapp), "Comedor");

        assertEquals("WHATSAPP", info.primerTipo());
        assertEquals("+5491112345678", info.primerDetalle());
        assertEquals("DONANTE:7", info.usuarioId());
    }

    @Test
    @DisplayName("NotificacionesClient incluye el enlace configurable al mapa de seguimiento para donante y entidad")
    void notificacionesClientIncluyeLinkSeguimiento() throws Exception {
        var interceptor = org.mockito.Mockito.mock(ar.edu.utn.frba.dds.logistica.config.ServiceTokenInterceptor.class);
        NotificacionesClient client = new NotificacionesClient("http://notificaciones:8082", interceptor, "https://donatrack.org/");
        var field = NotificacionesClient.class.getDeclaredField("restTemplate");
        field.setAccessible(true);
        org.springframework.web.client.RestTemplate restTemplate = (org.springframework.web.client.RestTemplate) field.get(client);
        restTemplate.getInterceptors().clear();
        var server = org.springframework.test.web.client.MockRestServiceServer.createServer(restTemplate);

        server.expect(org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo("http://notificaciones:8082/notificaciones"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath("$.usuarioId").value("DONANTE:7"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("https://donatrack.org/donante/seguimiento")))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess());

        server.expect(org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo("http://notificaciones:8082/notificaciones"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath("$.usuarioId").value("ENTIDAD:3"))
                .andExpect(org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath("$.mensaje")
                        .value(org.hamcrest.Matchers.containsString("https://donatrack.org/entidad/seguimiento")))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess());

        client.notificarInicioRuta("donante@test.com", "EMAIL", "DONANTE:7");
        client.notificarInicioRutaEntidad("comedor@test.com", "EMAIL", "ENTIDAD:3");

        server.verify();
    }

    // --- confirmarRecepcion ---

    @Test
    @DisplayName("confirmarRecepcion - llama confirmarEntrega en donaciones-service")
    void confirmarRecepcion_llamaConfirmarEntregaEnDonacionesService() {
        Entrega entrega = entregaConId("e-5", "don-5");
        entrega.marcarEnTraslado("cam-1");
        agregarEvidencia(entrega);
        RutaReparto ruta = rutaConEntregas("r-20", entrega);

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-5")).thenReturn(null);

        rutaService.confirmarRecepcion("e-5");

        verify(donacionesClient).confirmarEntrega("don-5");
    }

    @Test
    @DisplayName("confirmarRecepcion - si donaciones no responde, queda pendiente y se puede reintentar")
    void confirmarRecepcion_sinDonacionesQuedaPendienteYSeReintenta() {
        Entrega entrega = entregaConId("e-6", "don-6");
        entrega.marcarEnTraslado("cam-1");
        agregarEvidencia(entrega);
        RutaReparto ruta = rutaConEntregas("r-21", entrega);

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        org.mockito.Mockito.doThrow(new ar.edu.utn.frba.dds.logistica.integraciones.DonacionesNoDisponibleException("caído", null))
                .doNothing().when(donacionesClient).confirmarEntrega("don-6");

        assertThrows(ar.edu.utn.frba.dds.logistica.integraciones.DonacionesNoDisponibleException.class,
                () -> rutaService.confirmarRecepcion("e-6"));
        assertEquals(EstadoEntrega.CONFIRMACION_PENDIENTE, entrega.getEstado());

        rutaService.confirmarRecepcion("e-6");
        assertEquals(EstadoEntrega.ENTREGADA, entrega.getEstado());
        verify(donacionesClient, org.mockito.Mockito.times(2)).confirmarEntrega("don-6");
    }

    @Test
    @DisplayName("confirmarRecepcion - notifica entrega exitosa cuando hay medio de contacto")
    void confirmarRecepcion_notificaEntregaExitosaCuandoHayMedioContacto() {
        Entrega entrega = entregaConId("e-5", "don-5");
        entrega.marcarEnTraslado("cam-1");
        agregarEvidencia(entrega);
        RutaReparto ruta = rutaConEntregas("r-20", entrega);
        InfoNotificacionDonacion info = infoConMedio(5L, "WHATSAPP", "+5491112345678");

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-5")).thenReturn(info);

        rutaService.confirmarRecepcion("e-5");

        verify(notificacionesClient).notificarEntregaExitosa(eq("+5491112345678"), eq("WHATSAPP"), any(), eq("DONANTE:7"));
    }

    @Test
    @DisplayName("confirmarRecepcion - cambia estado a ENTREGADA")
    void confirmarRecepcion_cambiaEstadoAEntregada() {
        Entrega entrega = entregaConId("e-5", "don-5");
        entrega.marcarEnTraslado("cam-1");
        agregarEvidencia(entrega);
        RutaReparto ruta = rutaConEntregas("r-20", entrega);

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-5")).thenReturn(null);

        rutaService.confirmarRecepcion("e-5");

        assertEquals(EstadoEntrega.ENTREGADA, entrega.getEstado());
    }

    // --- informarNoRecibida ---

    @Test
    @DisplayName("informarNoRecibida - llama reportarEntregaFallida con motivo")
    void informarNoRecibida_llamaReportarEntregaFallidaEnDonacionesService() {
        Entrega entrega = entregaConId("e-7", "don-7");
        entrega.marcarEnTraslado("cam-1");
        RutaReparto ruta = rutaConEntregas("r-30", entrega);

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-7")).thenReturn(null);

        rutaService.informarNoRecibida("e-7", "nadie en domicilio");

        verify(donacionesClient).reportarEntregaFallida("don-7", "nadie en domicilio");
    }

    @Test
    @DisplayName("informarNoRecibida - notifica entrega fallida cuando hay medio de contacto")
    void informarNoRecibida_notificaEntregaFallidaCuandoHayMedioContacto() {
        Entrega entrega = entregaConId("e-7", "don-7");
        entrega.marcarEnTraslado("cam-1");
        RutaReparto ruta = rutaConEntregas("r-30", entrega);
        InfoNotificacionDonacion info = infoConMedio(7L, "EMAIL", "entidad@mail.com");

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-7")).thenReturn(info);

        rutaService.informarNoRecibida("e-7", "nadie en domicilio");

        verify(notificacionesClient).notificarEntregaFallida("entidad@mail.com", "EMAIL", "nadie en domicilio", "DONANTE:7");
    }

    // --- registrarNoSatisfactoria ---

    @Test
    @DisplayName("registrarNoSatisfactoria - llama reportarEntregaFallida con motivo")
    void registrarNoSatisfactoria_llamaReportarEntregaFallidaEnDonacionesService() {
        Entrega entrega = entregaConId("e-9", "don-9");
        RutaReparto ruta = rutaConEntregas("r-40", entrega);

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-9")).thenReturn(null);

        rutaService.registrarNoSatisfactoria("e-9", "productos dañados");

        verify(donacionesClient).reportarEntregaFallida("don-9", "productos dañados");
    }

    @Test
    @DisplayName("registrarNoSatisfactoria - notifica entrega fallida cuando hay medio de contacto")
    void registrarNoSatisfactoria_notificaEntregaFallidaCuandoHayMedioContacto() {
        Entrega entrega = entregaConId("e-9", "don-9");
        RutaReparto ruta = rutaConEntregas("r-40", entrega);
        InfoNotificacionDonacion info = infoConMedio(9L, "EMAIL", "entidad@mail.com");

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(ruta)).thenReturn(ruta);
        when(donacionesClient.obtenerInfoNotificacion("don-9")).thenReturn(info);

        rutaService.registrarNoSatisfactoria("e-9", "productos dañados");

        verify(notificacionesClient).notificarEntregaFallida("entidad@mail.com", "EMAIL", "productos dañados", "DONANTE:7");
    }

    // --- listarEntregasParaRevisionAdmin ---

    @Test
    @DisplayName("listarEntregasParaRevisionAdmin - retorna entregas en estado fallido")
    void listarParaRevisionAdmin_retornaEntregasEnEstadoFallido() {
        Entrega fallida = entregaConId("e-1", "don-1");
        fallida.marcarEnTraslado("cam-1");
        fallida.informarNoRecibida("nadie en domicilio");

        Entrega entregada = entregaConId("e-2", "don-2");
        entregada.setEstado(EstadoEntrega.ENTREGADA);

        RutaReparto ruta = rutaConEntregas("r-1", fallida, entregada);
        when(rutaRepository.findAll()).thenReturn(List.of(ruta));

        List<Entrega> pendientes = rutaService.listarEntregasParaRevisionAdmin();

        assertEquals(1, pendientes.size());
        assertEquals(EstadoEntrega.NO_RECIBIDA, pendientes.get(0).getEstado());
    }

    // --- revisarYReplanificar ---

    @Test
    @DisplayName("revisarYReplanificar - cambia estado a PENDIENTE y agrega dictamen")
    void revisarYReplanificar_cambiaEstadoAPendienteYAgregaDictamen() {
        Entrega entrega = entregaConId("e-1", "don-1");
        entrega.marcarEnTraslado("cam-1");
        entrega.informarNoRecibida("domicilio cerrado");
        RutaReparto ruta = rutaConEntregas("r-1", entrega);

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));
        when(rutaRepository.save(any(RutaReparto.class))).thenAnswer(i -> i.getArgument(0));

        Entrega actualizada = rutaService.revisarYReplanificar("e-1", "Reprogramar para turno mañana");

        assertEquals(EstadoEntrega.PENDIENTE, actualizada.getEstado());
        assertTrue(actualizada.getMotivoDeIncidencia().contains("Reprogramar para turno mañana"));
    }

    @Test
    @DisplayName("revisarYReplanificar - lanza excepcion si entrega no esta en estado fallido")
    void revisarYReplanificar_lanzaExcepcionSiEntregaNoEstaEnEstadoFallido() {
        Entrega entrega = entregaConId("e-2", "don-2");
        entrega.setEstado(EstadoEntrega.ENTREGADA);
        RutaReparto ruta = rutaConEntregas("r-1", entrega);

        when(rutaRepository.findAll()).thenReturn(List.of(ruta));

        assertThrows(IllegalStateException.class, () ->
            rutaService.revisarYReplanificar("e-2", "Dictamen irrelevante")
        );
    }
}
