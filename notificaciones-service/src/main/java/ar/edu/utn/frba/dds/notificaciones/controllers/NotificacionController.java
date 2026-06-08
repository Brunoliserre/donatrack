package ar.edu.utn.frba.dds.notificaciones.controllers;

import ar.edu.utn.frba.dds.notificaciones.dto.NotificacionRequestDTO;
import ar.edu.utn.frba.dds.notificaciones.services.NotificacionService;
import org.springframework.http.ResponseEntity;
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
}
