package ar.edu.utn.frba.dds.auth.choferes;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** La web lo llama con el token del administrador (ver ApiConfig). */
@RestController
@RequestMapping("/api/choferes")
public class ChoferApiController {
    private final ChoferAccountService choferes;

    public ChoferApiController(ChoferAccountService choferes) { this.choferes = choferes; }

    @PostMapping
    public ResponseEntity<ChoferAccountService.NuevoChofer> crear(@RequestBody Map<String, String> body) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(choferes.create(body.get("nombre"), body.get("email"), body.get("camionId")));
    }

    @ExceptionHandler(ChoferAccountService.ChoferException.class)
    public ResponseEntity<Map<String, String>> rechazado(ChoferAccountService.ChoferException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }
}
