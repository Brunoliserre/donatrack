package ar.edu.utn.frba.dds.donaciones.dto;

import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDonante;
import ar.edu.utn.frba.dds.donaciones.models.entities.donantes.TipoDocumento;

/** Datos mínimos necesarios para elegir un donante al registrar una carga. */
public record DonanteSelectorDto(Long id, String nombreRazonSocial, TipoDonante tipoDonante,
                                 TipoDocumento tipoDocumento, long documento) { }
