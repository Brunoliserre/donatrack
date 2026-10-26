package ar.edu.utn.frba.dds.notificaciones.config;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Las bases creadas antes guardaban el tipo, el medio y el estado como ENUM de MySQL, con los valores de ese momento:
 * un tipo de evento nuevo (por ejemplo RECUPERAR_CONTRASENA) no se podía guardar, y ddl-auto=update no lo corrige.
 * Al arrancar se pasan esas columnas a texto, como las mapea ahora Notificacion. En una base nueva no hace nada.
 */
@Component
public class ColumnasEnumComoTexto implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(ColumnasEnumComoTexto.class);
    private static final List<String[]> COLUMNAS = List.of(
            new String[] {"tipo_evento", "40"}, new String[] {"tipo_medio", "20"}, new String[] {"estado", "20"});

    private final JdbcTemplate jdbc;

    public ColumnasEnumComoTexto(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    public void run(ApplicationArguments args) {
        for (String[] columna : COLUMNAS) {
            try {
                List<String> tipo = jdbc.queryForList("SELECT DATA_TYPE FROM information_schema.COLUMNS"
                        + " WHERE TABLE_SCHEMA = DATABASE() AND LOWER(TABLE_NAME) = 'notificaciones' AND COLUMN_NAME = ?",
                        String.class, columna[0]);
                if (tipo.isEmpty() || !"enum".equalsIgnoreCase(tipo.get(0))) continue;
                jdbc.execute("ALTER TABLE notificaciones MODIFY " + columna[0] + " VARCHAR(" + columna[1] + ")");
                log.info("Columna notificaciones.{} convertida de ENUM a VARCHAR", columna[0]);
            } catch (RuntimeException e) {
                log.warn("No se pudo revisar la columna notificaciones.{}: {}", columna[0], e.getMessage());
            }
        }
    }
}
