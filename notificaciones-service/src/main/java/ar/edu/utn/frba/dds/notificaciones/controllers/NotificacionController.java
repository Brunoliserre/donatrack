package ar.edu.utn.frba.dds.notificaciones.controllers;

import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionBellDTO;
import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionRequestDTO;
import ar.edu.utn.frba.dds.notificaciones.services.NotificacionService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notificaciones")
public class NotificacionController {

    private final NotificacionService notificacionService;

    public NotificacionController(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @PostMapping
    public ResponseEntity<Void> recibirNotificacion(@RequestBody NotificacionRequestDTO dto) {
        notificacionService.notificar(dto);
        return ResponseEntity.ok().build();
    }

    /** La campanita: las últimas notificaciones de quien consulta (su rol y su id, tomados del token). */
    @GetMapping("/mias")
    public List<NotificacionBellDTO> mias(@AuthenticationPrincipal Jwt jwt) {
        return notificacionService.listarDeUsuario(usuarioId(jwt));
    }

    @PostMapping("/mias/leidas")
    public ResponseEntity<Void> marcarLeidas(@AuthenticationPrincipal Jwt jwt) {
        notificacionService.marcarLeidas(usuarioId(jwt));
        return ResponseEntity.noContent().build();
    }

    private static String usuarioId(Jwt jwt) {
        return jwt.getClaimAsString("role") + ":" + jwt.getClaimAsString("business_id");
    }
}
