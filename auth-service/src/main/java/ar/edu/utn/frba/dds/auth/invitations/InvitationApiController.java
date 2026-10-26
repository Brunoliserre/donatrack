package ar.edu.utn.frba.dds.auth.invitations;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Lo llama donaciones con el token de servicio al registrar un donante en el depósito (ver ApiConfig). */
@RestController
@RequestMapping("/api/invitaciones")
public class InvitationApiController {
    private final InvitationService invitations;

    public InvitationApiController(InvitationService invitations) { this.invitations = invitations; }

    public record InvitacionRequest(String email, String nombre, Long donanteId) { }

    @PostMapping
    public ResponseEntity<Map<String, String>> crear(@RequestBody InvitacionRequest body) {
        String link = invitations.invite(body.email(), body.nombre(), body.donanteId() == null ? 0 : body.donanteId());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("link", link));
    }

    @ExceptionHandler(InvitationService.ExistingAccountException.class)
    public ResponseEntity<Map<String, String>> yaTieneCuenta(InvitationService.ExistingAccountException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalida(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }
}
