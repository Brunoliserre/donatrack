package ar.edu.utn.frba.dds.incentivos_service;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import java.util.Optional;

/**
 * Imprime un check/cruz por cada test en la consola de "mvn test", con el
 * nombre (o @DisplayName) de cada uno. Se auto-registra para todos los tests
 * del modulo via META-INF/services (ver junit-platform.properties).
 */
public class ConsoleTestWatcher implements TestWatcher {

    @Override
    public void testSuccessful(ExtensionContext context) {
        System.out.println("  [OK]   " + tituloDe(context));
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        System.out.println("  [FAIL] " + tituloDe(context) + "  (" + cause.getClass().getSimpleName() + ")");
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        System.out.println("  - " + tituloDe(context) + " (abortado)");
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        System.out.println("  - " + tituloDe(context) + " (deshabilitado)");
    }

    private String tituloDe(ExtensionContext context) {
        String clase = context.getTestClass().map(Class::getSimpleName).orElse("");
        return clase + " > " + context.getDisplayName();
    }
}
