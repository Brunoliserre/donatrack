package ar.edu.utn.frba.dds.donaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.Donante;
import ar.edu.utn.frba.dds.donaciones.models.entities.necesidades.EntidadBeneficiaria;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Regresión: los medios de contacto y los representantes que llegan por JSON (el alta desde el auth-service) se
 * guardaban sin su dueño, porque la relación la guarda el lado "muchos". Sin contactos vinculados no se notificaba
 * a nadie.
 */
class ContactosVinculadosTest {

    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    @Test
    @DisplayName("los medios de contacto del donante quedan vinculados a él")
    void contactosDelDonante() throws Exception {
        Donante donante = json.readValue("""
                {"nombreRazonSocial":"Ana Pérez","tipoDonante":"HUMANO","tipoDocumento":"DNI","documento":30111222,
                 "mediosContactos":[{"tipo":"EMAIL","detalle":"ana@mail.com","esPredeterminado":true},
                                    {"tipo":"TELEFONO","detalle":"1144445555","esPredeterminado":false}]}
                """, Donante.class);

        assertEquals(2, donante.getMediosContactos().size());
        donante.getMediosContactos().forEach(medio -> assertSame(donante, medio.getDonante()));
        assertEquals("ana@mail.com", donante.obtenerMedioPredeterminado().getDetalle());
    }

    @Test
    @DisplayName("los representantes de la entidad y sus contactos quedan vinculados")
    void representantesDeLaEntidad() throws Exception {
        EntidadBeneficiaria entidad = json.readValue("""
                {"razonSocial":"Comedor","direccion":"Medrano 951",
                 "representantes":[{"nombre":"Comedor","mediosContacto":[{"tipo":"EMAIL","detalle":"comedor@mail.com"}]}]}
                """, EntidadBeneficiaria.class);

        var representante = entidad.getRepresentantes().get(0);
        assertSame(entidad, representante.getEntidadBeneficiaria());
        assertSame(representante, representante.getMediosContacto().get(0).getRepresentante());
    }
}
