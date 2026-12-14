package es.safareyes.schoolevents.dtos;

import es.safareyes.schoolevents.entities.TipoNotificacion;
import es.safareyes.schoolevents.entities.TipoRecurso;

import java.time.LocalDateTime;

public record NotificacionDTO(
        Integer id,
        TipoNotificacion tipo,
        String mensaje,
        TipoRecurso recurso,
        Integer recursoId,
        LocalDateTime creadaEn,
        boolean leida
) {
}
