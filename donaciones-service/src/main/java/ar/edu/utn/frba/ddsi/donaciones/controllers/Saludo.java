package ar.edu.utn.frba.ddsi.donaciones.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Saludo {

    @GetMapping("/donaciones/saludo")
    public String saludar() {
        return "hola desde el servicio de donaciones";
    }
}
