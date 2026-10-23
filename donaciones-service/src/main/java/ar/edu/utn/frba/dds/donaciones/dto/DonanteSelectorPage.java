package ar.edu.utn.frba.dds.donaciones.dto;

import java.util.List;

/** Página sin total: evita una consulta COUNT adicional en cada búsqueda del selector. */
public record DonanteSelectorPage(List<DonanteSelectorDto> donantes, boolean hayMas) { }
