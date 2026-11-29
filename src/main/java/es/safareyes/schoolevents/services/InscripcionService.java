package es.safareyes.schoolevents.services;

import es.safareyes.schoolevents.dtos.AgendaEventoDTO;
import es.safareyes.schoolevents.dtos.InscripcionDTO;
import es.safareyes.schoolevents.entities.*;
import es.safareyes.schoolevents.excepciones.AccesoDenegado;
import es.safareyes.schoolevents.excepciones.ElementoDuplicado;
import es.safareyes.schoolevents.excepciones.ElementoNoEncontrado;
import es.safareyes.schoolevents.excepciones.ReglaNegocioException;
import es.safareyes.schoolevents.mappers.InscripcionMapper;
import es.safareyes.schoolevents.repositories.IEventoRepository;
import es.safareyes.schoolevents.repositories.IInscripcionRepository;
import es.safareyes.schoolevents.repositories.IUsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@AllArgsConstructor
@Slf4j
public class InscripcionService {

    private IInscripcionRepository inscripcionRepository;
    private IEventoRepository eventoRepository;
    private IUsuarioRepository usuarioRepository;
    private NotificacionService notificacionService;
    private InscripcionMapper mapper;

    @Transactional
    public InscripcionDTO inscribirse(Integer idEvento, TipoInscripcion tipo, Integer idUsuario) {

        Usuario estudiante = buscarUsuario(idUsuario);
        if (estudiante.getRol() != RolUsuario.ESTUDIANTE) {
            throw new AccesoDenegado("Solo los estudiantes se pueden inscribir");
        }

        Evento evento = buscarEvento(idEvento);
        if (evento.getEstado() == EstadoEvento.BORRADOR) {
            throw new ElementoNoEncontrado("No existe el evento con id " + idEvento);
        }

        // No se puede inscribir en eventos cancelados o finalizados ni fuera de plazo
        if (evento.getEstado() != EstadoEvento.PUBLICADO) {
            throw new ReglaNegocioException("No se puede inscribir en un evento " + evento.getEstado());
        }
        boolean fueraDePlazo;
        if (evento.getFechaLimite() != null) {
            fueraDePlazo = LocalDate.now().isAfter(evento.getFechaLimite());
        } else {
            LocalDateTime inicio = LocalDateTime.of(evento.getFechaInicio(), evento.getHoraInicio());
            fueraDePlazo = !LocalDateTime.now().isBefore(inicio);
        }
        if (fueraDePlazo) {
            throw new ReglaNegocioException("El plazo de inscripción de \"" + evento.getTitulo() + "\" ya terminó");
        }

        // Si el evento tiene cursos, solo para esos cursos (solo podrán los cursos especificados)
        if (!evento.getCursos().isEmpty()) {
            boolean esDeSuCurso = false;
            for (Curso curso : evento.getCursos()) {
                if (curso.getId().equals(estudiante.getCurso().getId())) {
                    esDeSuCurso = true;
                }
            }
            if (!esDeSuCurso) {
                throw new AccesoDenegado("Este evento no está abierto a tu curso");
            }
        }

        // Una sola inscripcion por persona y evento; cambiar de tipo actualiza la existente
        Inscripcion inscripcion = inscripcionRepository.findByUsuarioIdAndEventoId(idUsuario, idEvento).orElse(null);
        Integer posicionLiberada = null;

        if (inscripcion == null) {
            inscripcion = new Inscripcion();
            inscripcion.setUsuario(estudiante);
            inscripcion.setEvento(evento);
            inscripcion.setTipo(tipo);
            if (tipo == TipoInscripcion.ASISTIRE) {
                asignarPlaza(evento, inscripcion);
            }

        } else if (inscripcion.getTipo() == tipo) {
            throw new ElementoDuplicado("Ya estás inscrito en este evento como " + tipo);

        } else if (tipo == TipoInscripcion.ME_INTERESA) {
            // Pasa de "asistire" a "me interesa", es decir deja libre su plaza
            posicionLiberada = liberarPlaza(evento, inscripcion);
            inscripcion.setTipo(TipoInscripcion.ME_INTERESA);
            inscripcion.setEstado(null);
            inscripcion.setPosicionEspera(null);
            inscripcion.setAsistio(null);

        } else {
            inscripcion.setTipo(TipoInscripcion.ASISTIRE);
            asignarPlaza(evento, inscripcion);
        }

        inscripcionRepository.save(inscripcion);
        log.info("Inscripción del usuario {} en el evento {}: {} {}", idUsuario, idEvento,
                inscripcion.getTipo(), inscripcion.getEstado());

        if (posicionLiberada != null) {
            adelantarListaEspera(idEvento, posicionLiberada);
        }
        return mapper.toDTO(inscripcion);
    }

    // Agenda del usuario
    public List<AgendaEventoDTO> agenda(Integer idUsuario, TipoInscripcion tipo) {
        buscarUsuario(idUsuario);
        return mapper.toAgendaDTO(inscripcionRepository.findAgenda(idUsuario, tipo));
    }


    // Devolver personas inscritas
    @Transactional
    public Page<InscripcionDTO> inscritos(Integer idEvento, Integer idUsuario, Pageable pageable) {
        Evento evento = buscarEvento(idEvento);
        comprobarOrganizador(evento, buscarUsuario(idUsuario));
        return inscripcionRepository.buscarInscritosEvento(idEvento, pageable).map(mapper::toDTO);
    }


    // pasar la lista de inscripciones
    @Transactional
    public InscripcionDTO pasarLista(Integer idEvento, Integer idInscripcion, boolean asistio, Integer idUsuario) {

        Evento evento = buscarEvento(idEvento);
        comprobarOrganizador(evento, buscarUsuario(idUsuario));

        Inscripcion inscripcion = inscripcionRepository.findById(idInscripcion)
                .orElseThrow(() -> new ElementoNoEncontrado(
                        "No existe la inscripción " + idInscripcion + " en el evento " + idEvento));

        if (!inscripcion.getEvento().getId().equals(idEvento)) {
            throw new ElementoNoEncontrado("No existe la inscripción " + idInscripcion + " en el evento " + idEvento);
        }
        if (evento.getEstado() != EstadoEvento.PUBLICADO && evento.getEstado() != EstadoEvento.FINALIZADO) {
            throw new ReglaNegocioException("No se pasa lista en un evento " + evento.getEstado());
        }
        if (LocalDate.now().isBefore(evento.getFechaInicio())) {
            throw new ReglaNegocioException("La lista se pasa el día del evento, no antes");
        }
        if (inscripcion.getEstado() != EstadoInscripcion.CONFIRMADA) {
            throw new ReglaNegocioException("Solo se pasa lista a inscripciones con plaza confirmada");
        }

        inscripcion.setAsistio(asistio);
        inscripcionRepository.save(inscripcion);
        log.info("Lista del evento {}: inscripción {} asistió={}", idEvento, idInscripcion, asistio);
        return mapper.toDTO(inscripcion);
    }

    @Transactional
    public void borrarse(Integer idEvento, Integer idUsuario) {

        Inscripcion inscripcion = inscripcionRepository.findByUsuarioIdAndEventoId(idUsuario, idEvento)
                .orElseThrow(() -> new ElementoNoEncontrado("No estás inscrito en el evento " + idEvento));

        Evento evento = inscripcion.getEvento();
        if (evento.getEstado() == EstadoEvento.FINALIZADO) {
            throw new ReglaNegocioException("No te puedes borrar de un evento que ya ha terminado");
        }

        // En un evento cancelado no hay plazas que repartir: se borra sin promocionar a nadie
        Integer posicionLiberada = null;
        if (evento.getEstado() != EstadoEvento.CANCELADO) {
            posicionLiberada = liberarPlaza(evento, inscripcion);
        }
        inscripcionRepository.delete(inscripcion);
        log.info("El usuario {} se ha borrado del evento {}", idUsuario, idEvento);

        if (posicionLiberada != null) {
            adelantarListaEspera(idEvento, posicionLiberada);
        }
    }


    // asignar plaza si queda aforo; si no, al final de la lista de espera
    private void asignarPlaza(Evento evento, Inscripcion inscripcion) {

        int aforo = evento.getAforoMaximo() != null ? evento.getAforoMaximo() : evento.getLugar().getAforoMaximo();
        long ocupadas = inscripcionRepository.countByEventoIdAndEstado(evento.getId(), EstadoInscripcion.CONFIRMADA);

        if (ocupadas < aforo) {
            inscripcion.setEstado(EstadoInscripcion.CONFIRMADA);
            inscripcion.setPosicionEspera(null);
        } else {
            Inscripcion ultima = inscripcionRepository
                    .findTopByEventoIdAndEstadoOrderByPosicionEsperaDesc(evento.getId(), EstadoInscripcion.EN_ESPERA)
                    .orElse(null);
            inscripcion.setEstado(EstadoInscripcion.EN_ESPERA);
            inscripcion.setPosicionEspera(ultima == null ? 1 : ultima.getPosicionEspera() + 1);
        }
    }


    // RN-05: si quien sale tenia plaza, entra el primero de la lista y se le avisa.
    // Devuelve el puesto que queda libre en la lista (para adelantar a los de detras) o null.
    private Integer liberarPlaza(Evento evento, Inscripcion saliente) {

        if (saliente.getEstado() == EstadoInscripcion.EN_ESPERA) {
            return saliente.getPosicionEspera();
        }
        if (saliente.getEstado() != EstadoInscripcion.CONFIRMADA) {
            return null;
        }

        Inscripcion primero = inscripcionRepository
                .findFirstByEventoIdAndEstadoOrderByPosicionEsperaAsc(evento.getId(), EstadoInscripcion.EN_ESPERA)
                .orElse(null);
        if (primero == null) {
            return null;
        }

        Integer posicion = primero.getPosicionEspera();
        primero.setEstado(EstadoInscripcion.CONFIRMADA);
        primero.setPosicionEspera(null);
        inscripcionRepository.save(primero);
        log.info("El usuario {} sale de la lista de espera del evento {}", primero.getUsuario().getId(), evento.getId());

        notificacionService.notificar(TipoNotificacion.PLAZA_OBTENIDA,
                "Ya tienes plaza en \"" + evento.getTitulo() + "\".",
                TipoRecurso.EVENTO, evento.getId(), List.of(primero.getUsuario()));
        return posicion;
    }


    // loos que estaban detras del puesto que queda libre avanzan uno
    private void adelantarListaEspera(Integer idEvento, Integer posicionLiberada) {

        List<Inscripcion> detras = inscripcionRepository.findByEventoIdAndEstadoAndPosicionEsperaGreaterThan(
                idEvento, EstadoInscripcion.EN_ESPERA, posicionLiberada);

        for (Inscripcion i : detras) {
            i.setPosicionEspera(i.getPosicionEspera() - 1);
        }
        inscripcionRepository.saveAll(detras);
    }

    // Asegurarnos que solo el organizador/administrador puede hacer una acción
    private void comprobarOrganizador(Evento evento, Usuario usuario) {
        boolean esAdmin = usuario.getRol() == RolUsuario.ADMIN;
        boolean esSuyo = evento.getOrganizador().getId().equals(usuario.getId());
        if (!esAdmin && !esSuyo) {
            throw new AccesoDenegado("Solo el organizador del evento o un administrador puede hacer esto");
        }
    }

    private Evento buscarEvento(Integer id) {
        return eventoRepository.findDetalleById(id)
                .orElseThrow(() -> new ElementoNoEncontrado("No existe el evento con id " + id));
    }


    private Usuario buscarUsuario(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ElementoNoEncontrado("No existe el usuario con id " + id));
    }

}
