package ar.edu.utn.frba.dds.donaciones.models.entities.categorias;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Clave para comparar nombres de categorías y subcategorías escritos a mano: sin importar mayúsculas, tildes ni
 * espacios de más ("  Abrigo ", "abrigo" y "ABRIGÓ" son la misma).
 */
public final class NombreCatalogo {
    private NombreCatalogo() { }

    public static String clave(String nombre) {
        if (nombre == null) return "";
        String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public static boolean mismo(String a, String b) {
        return clave(a).equals(clave(b));
    }
}
