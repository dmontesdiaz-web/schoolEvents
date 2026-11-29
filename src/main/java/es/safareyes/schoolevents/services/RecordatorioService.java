package es.safareyes.schoolevents.services;

import es.safareyes.schoolevents.entities.*;
import es.safareyes.schoolevents.repositories.IInscripcionRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@AllArgsConstructor
@Slf4j
public class RecordatorioService {

    private IInscripcionRepository inscripcionRepository;
    private NotificacionService notificacionService;

    @Transactional
    public int enviarRecordatorios24h() {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime limite = ahora.plusHours(24);

        List<Inscripcion> candidatas = inscripcionRepository
                .findByEstadoAndRecordatorio24hEnviadoFalseAndEventoEstadoAndEventoFechaInicioBetween(
                        EstadoInscripcion.CONFIRMADA, EstadoEvento.PUBLICADO,
                        ahora.toLocalDate(), limite.toLocalDate());
        List<Inscripcion> aAvisar = empiezanEntre(candidatas, ahora, limite);
        for (Inscripcion inscripcion : aAvisar) {
            inscripcion.setRecordatorio24hEnviado(true);
        }
        // aquí hago uso del auxiliar
        avisar(aAvisar, TipoNotificacion.RECORDATORIO_24H, "mañana");
        return aAvisar.size();
    }
    @Transactional
    public int enviarRecordatorios1h() {
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime limite = ahora.plusHours(1);

        List<Inscripcion> candidatas = inscripcionRepository
                .findByEstadoAndRecordatorio1hEnviadoFalseAndEventoEstadoAndEventoFechaInicioBetween(
                        EstadoInscripcion.CONFIRMADA, EstadoEvento.PUBLICADO,
                        ahora.toLocalDate(), limite.toLocalDate());

        List<Inscripcion> aAvisar = empiezanEntre(candidatas, ahora, limite);
        for (Inscripcion inscripcion : aAvisar) {
            inscripcion.setRecordatorio1hEnviado(true);
        }
        avisar(aAvisar, TipoNotificacion.RECORDATORIO_1H, "en una hora");
        return aAvisar.size();
    }

    private List<Inscripcion> empiezanEntre(List<Inscripcion> inscripciones, LocalDateTime desde,
                                            LocalDateTime hasta) {
        List<Inscripcion> resultado = new ArrayList<>();
        for (Inscripcion inscripcion : inscripciones) {
            Evento evento = inscripcion.getEvento();
            LocalDateTime inicio = LocalDateTime.of(evento.getFechaInicio(), evento.getHoraInicio());
            if (inicio.isAfter(desde) && !inicio.isAfter(hasta)) {
                resultado.add(inscripcion);
            }
        }
        return resultado;
    }

    // una notificación por cada eventoo
    private void avisar(List<Inscripcion> inscripciones, TipoNotificacion tipo, String cuando) {
        Map<Evento, List<Usuario>> porEvento = new LinkedHashMap<>();
        for (Inscripcion inscripcion : inscripciones) {
            porEvento.computeIfAbsent(inscripcion.getEvento(), e -> new ArrayList<>()).add(inscripcion.getUsuario());
        }
        for (Map.Entry<Evento, List<Usuario>> entrada : porEvento.entrySet()) {
            Evento evento = entrada.getKey();
            notificacionService.notificar(tipo,
                    "\"" + evento.getTitulo() + "\" empieza " + cuando + " (" + evento.getHoraInicio() + ").",
                    TipoRecurso.EVENTO, evento.getId(), entrada.getValue());
        }
        log.info("Recordatorios {} enviados: {}", tipo, inscripciones.size());
    }
}
