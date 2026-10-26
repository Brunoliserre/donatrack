package ar.edu.utn.frba.dds.web.controllers;

import ar.edu.utn.frba.dds.web.clients.ApiException;
import ar.edu.utn.frba.dds.web.clients.NotificacionesClient;
import ar.edu.utn.frba.dds.web.dto.NotificacionesDtos.Notificacion;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notificaciones")
public class NotificacionesController {
    private final NotificacionesClient client;

    public NotificacionesController(NotificacionesClient client) { this.client = client; }

    @GetMapping("/mias")
    public ResponseEntity<List<Notificacion>> mias() {
        try {
            return ResponseEntity.ok(client.mias());
        } catch (ApiException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }

    @PostMapping("/mias/leidas")
    public ResponseEntity<Void> marcarLeidas() {
        try {
            client.marcarLeidas();
            return ResponseEntity.noContent().build();
        } catch (ApiException exception) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }
}
