package ar.edu.utn.frba.dds.web.controllers;

import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

/** Permite abrir las mismas direcciones .html que se usaban en /front. */
@Controller
public class LegacyRouteController {
    private static final Set<String> PAGES = Set.of("auth/login", "auth/registro",
            "admin/registrar-donante", "admin/estado-donaciones", "admin/asignar-beneficiaria",
            "admin/camiones", "admin/ranking", "admin/importar-csv", "donante/donaciones",
            "donante/entidades", "donante/incentivos", "donante/seguimiento",
            "entidad/necesidades", "entidad/donaciones", "entidad/seguimiento");

    @GetMapping("/index.html")
    public String index() { return "redirect:/"; }

    @GetMapping("/{area}/{page}.html")
    public String page(@PathVariable String area, @PathVariable String page) {
        String path = area + "/" + page;
        if (!PAGES.contains(path)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return "redirect:/" + path;
    }
}
