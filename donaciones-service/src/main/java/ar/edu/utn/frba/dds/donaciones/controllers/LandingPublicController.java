package ar.edu.utn.frba.dds.donaciones.controllers;

import ar.edu.utn.frba.dds.donaciones.dto.LandingPublicResponse;
import ar.edu.utn.frba.dds.donaciones.services.LandingPublicService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/public/landing")
public class LandingPublicController {

    private static final Duration CACHE_TTL = Duration.ofSeconds(60);

    private final LandingPublicService landingPublicService;

    public LandingPublicController(LandingPublicService landingPublicService) {
        this.landingPublicService = landingPublicService;
    }

    @GetMapping
    public ResponseEntity<LandingPublicResponse> landing() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(CACHE_TTL).cachePublic())
                .body(landingPublicService.landing());
    }
}
