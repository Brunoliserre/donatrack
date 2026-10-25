package ar.edu.utn.frba.dds.logistica.storage;

import java.io.IOException;
import java.io.InputStream;

public interface AlmacenFotos {
    void guardar(String key, InputStream contenido, long tamanio, String contentType) throws IOException;
    InputStream descargar(String key) throws IOException;
    void eliminar(String key) throws IOException;
}
