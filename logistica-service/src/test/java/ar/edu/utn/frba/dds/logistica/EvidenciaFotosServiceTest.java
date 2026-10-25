package ar.edu.utn.frba.dds.logistica;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.FotoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.EvidenciaFotosService;
import ar.edu.utn.frba.dds.logistica.storage.AlmacenFotos;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EvidenciaFotosServiceTest {
    @Test
    void publicarGuardaLaMismaRutaQueContieneLaFotoMarcada() {
        RutaReparto rutaModificada = rutaConFoto(false);
        RutaReparto rutaDeOtraConsulta = rutaConFoto(false);
        RutaRepository rutas = mock(RutaRepository.class);
        when(rutas.findAll()).thenReturn(List.of(rutaModificada), List.of(rutaDeOtraConsulta));

        new EvidenciaFotosService(rutas, mock(AlmacenFotos.class)).publicar("entrega-1", "foto-1", true);

        ArgumentCaptor<RutaReparto> guardada = ArgumentCaptor.forClass(RutaReparto.class);
        verify(rutas).save(guardada.capture());
        assertTrue(guardada.getValue().buscarEntrega("entrega-1").orElseThrow().getFotos().get(0).isPublicada());
    }

    private static RutaReparto rutaConFoto(boolean publicada) {
        Entrega entrega = new Entrega();
        entrega.setId("entrega-1");
        entrega.setEstado(EstadoEntrega.ENTREGADA);
        FotoEntrega foto = new FotoEntrega("foto-1", "evidencias/entrega-1/foto-1.jpg", "image/jpeg", 100);
        foto.setPublicada(publicada);
        entrega.agregarFoto(foto);
        DestinoRuta destino = new DestinoRuta();
        destino.agregarEntrega(entrega);
        RutaReparto ruta = new RutaReparto();
        ruta.agregarDestino(destino);
        return ruta;
    }
}
