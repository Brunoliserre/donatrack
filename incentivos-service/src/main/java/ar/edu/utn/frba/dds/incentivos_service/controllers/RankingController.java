package ar.edu.utn.frba.dds.incentivos_service.controllers;

import ar.edu.utn.frba.dds.incentivos_service.dto.RankingDestacadosResponse;
import ar.edu.utn.frba.dds.incentivos_service.dto.RankingMensualResponse;
import ar.edu.utn.frba.dds.incentivos_service.services.RankingService;
import ar.edu.utn.frba.dds.incentivos_service.services.SchedulerIncentivosService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
    private final SchedulerIncentivosService cierre;

    public RankingController(RankingService rankingService, SchedulerIncentivosService cierre) {
        this.rankingService = rankingService;
        this.cierre = cierre;
    }

    /** El ranking de un mes (yyyy-MM); sin período, el mes en curso. Solo administración. */
    @GetMapping("/mensual")
    public RankingMensualResponse mensual(@RequestParam(required = false) String periodo) {
        return rankingService.obtener(parsear(periodo));
    }

    /**
     * Cierra a mano el ranking de un mes (yyyy-MM; sin período, el mes en curso). Si ya estaba cerrado lo reemplaza;
     * el cierre automático del día 1 vuelve a cerrar el mes anterior con la actividad completa. Solo administración.
     */
    @PostMapping("/mensual/cierres")
    public RankingMensualResponse cerrar(@RequestParam(required = false) String periodo) {
        YearMonth mes = parsear(periodo);
        try {
            var ranking = cierre.cerrar(mes);
            return RankingMensualResponse.de(mes, true, ranking.getEntradas());
        } catch (IllegalArgumentException futuro) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, futuro.getMessage());
        }
    }

    /** Los tres primeros del último mes cerrado, con su categoría. Público: se muestra en la landing. */
    @GetMapping("/mensual/destacados")
    public RankingDestacadosResponse destacados() {
        return rankingService.destacados();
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
