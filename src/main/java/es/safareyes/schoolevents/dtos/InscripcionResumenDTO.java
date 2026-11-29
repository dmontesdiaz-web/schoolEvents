package es.safareyes.schoolevents.dtos;

import es.safareyes.schoolevents.entities.EstadoInscripcion;
import es.safareyes.schoolevents.entities.TipoInscripcion;

public record InscripcionResumenDTO(TipoInscripcion tipo, EstadoInscripcion estado, Long total) {
}
