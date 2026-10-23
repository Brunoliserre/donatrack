package ar.edu.utn.frba.dds.web.services;

import ar.edu.utn.frba.dds.web.dto.DonacionesDtos.Donante;
import ar.edu.utn.frba.dds.web.dto.IncentivosDtos.RankingMensual;
import ar.edu.utn.frba.dds.web.viewmodels.RankingFila;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** Arma las filas del ranking: incentivos publica ids y números; el nombre y el tipo salen del padrón de donaciones. */
@Service
public class RankingService {

    /** El período pedido si tiene formato yyyy-MM; si falta o es inválido, el mes en curso. */
    public YearMonth periodo(String pedido) {
        try {
            return pedido == null || pedido.isBlank() ? YearMonth.now() : YearMonth.parse(pedido.trim());
        } catch (java.time.format.DateTimeParseException exception) {
            return YearMonth.now();
        }
    }

    public List<RankingFila> filas(RankingMensual ranking, List<Donante> donantes) {
        Map<Long, Donante> padron = donantes.stream()
                .collect(Collectors.toMap(Donante::id, Function.identity(), (a, b) -> a));
        return ranking.entradas().stream().map(entrada -> {
            Donante donante = padron.get(entrada.donanteId());
            return new RankingFila(entrada.posicion(),
                    donante != null ? donante.nombreRazonSocial() : "Donante #" + entrada.donanteId(),
                    tipo(donante), entrada.misionesCumplidas(), entrada.donaciones());
        }).toList();
    }

    private static String tipo(Donante donante) {
        if (donante == null || donante.tipoDonante() == null) return "—";
        return switch (donante.tipoDonante()) { case "HUMANO" -> "Humana"; case "JURIDICO" -> "Jurídica"; default -> "—"; };
    }
}
