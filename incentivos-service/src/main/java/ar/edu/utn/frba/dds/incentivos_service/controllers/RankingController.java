package ar.edu.utn.frba.dds.incentivos_service.controllers;

import ar.edu.utn.frba.dds.incentivos_service.dto.RankingMensualResponse;
import ar.edu.utn.frba.dds.incentivos_service.services.RankingService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/rankings")
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    /** El ranking de un mes (yyyy-MM); sin período, el mes en curso. Solo administración. */
    @GetMapping("/mensual")
    public RankingMensualResponse mensual(@RequestParam(required = false) String periodo) {
        return rankingService.obtener(parsear(periodo));
    }

    private static YearMonth parsear(String periodo) {
        if (periodo == null || periodo.isBlank()) return YearMonth.now();
        try {
            return YearMonth.parse(periodo.trim());
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El período debe tener el formato yyyy-MM (por ejemplo 2026-10).");
        }
    }
}
