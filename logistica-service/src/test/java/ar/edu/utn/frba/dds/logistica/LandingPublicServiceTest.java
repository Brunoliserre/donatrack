package ar.edu.utn.frba.dds.logistica;

import ar.edu.utn.frba.dds.logistica.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.Entrega;
import ar.edu.utn.frba.dds.logistica.models.entities.entregas.EstadoEntrega;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.DestinoRuta;
import ar.edu.utn.frba.dds.logistica.models.entities.rutas.RutaReparto;
import ar.edu.utn.frba.dds.logistica.repositories.RutaRepository;
import ar.edu.utn.frba.dds.logistica.services.LandingPublicService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LandingPublicServiceTest {

    @Mock
    RutaRepository rutaRepository;
    @InjectMocks
    LandingPublicService landingPublicService;

    @Test
    @DisplayName("landing - cuenta entidades distintas con al menos una entrega confirmada")
    void landing_cuentaEntidadesDistintasEntregadas() {
        when(rutaRepository.findAll()).thenReturn(List.of(rutaCon(entrega("e-1", EstadoEntrega.ENTREGADA),
                entrega("e-1", EstadoEntrega.ENTREGADA))));

        LandingPublicResponse response = landingPublicService.landing();

        assertEquals(1, response.entidadesBeneficiadas());
    }

    @Test
    @DisplayName("landing - ignora entregas no confirmadas y sin entidad asociada")
    void landing_ignoraNoConfirmadasYSinEntidad() {
        when(rutaRepository.findAll()).thenReturn(List.of(rutaCon(
                entrega("e-1", EstadoEntrega.ENTREGADA),
                entrega("e-2", EstadoEntrega.PENDIENTE),
                entrega(null, EstadoEntrega.ENTREGADA))));

        LandingPublicResponse response = landingPublicService.landing();

        assertEquals(1, response.entidadesBeneficiadas());
    }

    private RutaReparto rutaCon(Entrega... entregas) {
        DestinoRuta destino = new DestinoRuta();
        for (Entrega entrega : entregas) {
            destino.agregarEntrega(entrega);
        }
        RutaReparto ruta = new RutaReparto();
        ruta.setId("r-1");
        ruta.agregarDestino(destino);
        return ruta;
    }

    private Entrega entrega(String entidadId, EstadoEntrega estado) {
        Entrega entrega = new Entrega();
        entrega.setEntidadBeneficiariaId(entidadId);
        entrega.setEstado(estado);
        return entrega;
    }
}
