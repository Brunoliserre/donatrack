package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import java.util.function.Supplier;
import org.springframework.ui.Model;

/** Una API caída afecta su componente, no reemplaza la página completa. */
public final class PageData {
    private PageData() { }

    public static <T> T load(Model model, String name, Supplier<T> request, T fallback) {
        T value;
        try {
            value = request.get();
        } catch (ApiException exception) {
            model.addAttribute(name + "Error", exception.getMessage());
            value = fallback;
        }
        model.addAttribute(name, value);
        return value;
    }
}
