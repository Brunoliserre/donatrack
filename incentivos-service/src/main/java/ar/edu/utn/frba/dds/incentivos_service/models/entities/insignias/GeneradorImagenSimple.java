package ar.edu.utn.frba.dds.incentivos_service.models.entities.insignias;

/**
 * Implementacion minima sin dependencias externas: reutiliza la imagen base
 * tal cual. Sirve como generador por defecto mientras no haya integracion
 * con un servicio real de generacion de imagenes (fuera del alcance de esta entrega).
 */
public class GeneradorImagenSimple implements GeneradorImagen {
    @Override
    public String generar(String textoDescriptivo, String imagenBase) {
        return imagenBase;
    }
}
