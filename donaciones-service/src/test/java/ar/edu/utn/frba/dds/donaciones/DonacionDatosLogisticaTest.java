package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.dds.donaciones.dto.BienRequestDTO;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.Bien;
import ar.edu.utn.frba.dds.donaciones.models.entities.bienes.UnidadMedida;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Categoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.categorias.Subcategoria;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.AsignacionDonacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.donaciones.Donacion;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.NecesidadExtraordinaria;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Lo que la donación publica para que logística planifique: peso, volumen y adónde va. */
@DisplayName("Datos de la donación para logística")
class DonacionDatosLogisticaTest {

    private static final Subcategoria SILLAS = new Subcategoria("Sillas", new Categoria("Muebles", true), false);

    private static Bien bien(int cantidad, Double peso, Double volumen) {
        BienRequestDTO pedido = new BienRequestDTO();
        pedido.setDescripcion("Silla");
        pedido.setSubcategoria(SILLAS);
        pedido.setCantidad(cantidad);
        pedido.setUnidadMedida(new UnidadMedida("unidad"));
        pedido.setUsado(false);
        pedido.setPesoKgPorUnidad(peso);
        pedido.setVolumenM3PorUnidad(volumen);
        return pedido.aBien();
    }

    private static JsonNode json(Donacion donacion) {
        return new ObjectMapper().findAndRegisterModules().valueToTree(donacion);
    }

    @Test
    @DisplayName("con peso y volumen por unidad, publica los totales")
    void totales() {
        JsonNode publicada = json(new Donacion(List.of(bien(4, 5.0, 0.1), bien(2, 1.5, 0.05))));

        assertEquals(23.0, publicada.get("pesoTotalKg").asDouble(), 1e-9);
        assertEquals(0.5, publicada.get("volumenTotalM3").asDouble(), 1e-9);
    }

    @Test
    @DisplayName("si algún bien no los informa (o vienen en cero) el total queda null y logística estima")
    void sinDatos() {
        JsonNode publicada = json(new Donacion(List.of(bien(4, 5.0, 0.1), bien(2, 0.0, null))));

        assertTrue(publicada.get("pesoTotalKg").isNull());
        assertTrue(publicada.get("volumenTotalM3").isNull());
    }

    @Test
    @DisplayName("una donación asignada informa la entidad destino con su dirección y ubicación")
    void entidadDestino() {
        EntidadBeneficiaria entidad = new EntidadBeneficiaria("Comedor Norte", "Av. Rivadavia 5000, CABA");
        entidad.setId(3L);
        entidad.setLatitud(-34.6183);
        entidad.setLongitud(-58.4364);
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(SILLAS, "Sillas", 4);
        entidad.registrarNecesidad(necesidad);
        Donacion donacion = new Donacion(List.of(bien(4, null, null)));
        donacion.marcarAsignacionRealizada(new AsignacionDonacion(donacion, necesidad, 1.0, LocalDate.now()));

        JsonNode destino = json(donacion).get("entidadDestino");
        assertEquals(3L, destino.get("id").asLong());
        assertEquals("Av. Rivadavia 5000, CABA", destino.get("direccion").asText());
        assertEquals(-34.6183, destino.get("latitud").asDouble());

        assertTrue(json(new Donacion(List.of(bien(1, null, null)))).get("entidadDestino").isNull(), "sin asignar");
    }
}
