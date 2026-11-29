package es.safareyes.schoolevents.services;

import es.safareyes.schoolevents.dtos.*;
import es.safareyes.schoolevents.entities.*;
import es.safareyes.schoolevents.especificaciones.EventoSpecificaciones;
import es.safareyes.schoolevents.excepciones.*;
import es.safareyes.schoolevents.mappers.EventoMapper;
import es.safareyes.schoolevents.repositories.*;
import jakarta.transaction.Transactional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class EventoService {

    private IEventoRepository repository;
    private IUsuarioRepository usuarioRepository;
    private IInscripcionRepository inscripcionRepository;
    private ILugarRepository lugarRepository;
    private ICategoriaRepository categoriaRepository;
    private ICursoRepository cursoRepository;
    private ICambioEventoRepository cambioEventoRepository;
    private NotificacionService notificacionService;
    private EventoMapper mapper;

    public Page<EventoResumenDTO> filtrar(Integer idCategoria, Integer idCurso, String texto,
                                          LocalDate desde, LocalDate hasta, Pageable pageable) {

        // solo los visiblesy se añade un filtro por cada parámetro que llega
        Specification<Evento> filtro = EventoSpecificaciones.visibles();
        if (idCategoria != null) {
            filtro = filtro.and(EventoSpecificaciones.deCategoria(idCategoria));
        }
        if (idCurso != null) {
            filtro = filtro.and(EventoSpecificaciones.paraCurso(idCurso));
        }
        if (texto != null && !texto.isBlank()) {
            filtro = filtro.and(EventoSpecificaciones.conTexto(texto));
        }
        if (desde != null) {
            filtro = filtro.and(EventoSpecificaciones.desde(desde));
        }
        if (hasta != null) {
            filtro = filtro.and(EventoSpecificaciones.hasta(hasta));
        }

        // convierte cada evento y conserva los datos de la página (total, número..)
        return repository.findAll(filtro, pageable).map(mapper::toResumenDTO);
    }

    public List<DiaCalendarioDTO> calendario(Integer mes, Integer anio) {

        if (mes < 1 || mes > 12) {
            throw new ReglaNegocioException("El mes va de 1 a 12");
        }
        if (anio < 2000) {
            throw new ReglaNegocioException("Año no válido");
        }

        List<DiaCalendarioDTO> dias = new ArrayList<>();
        LocalDate diaActual = null;
        List<EventoCalendarioDTO> eventosDelDia = null;

        for (EventoCalendarioView fila : repository.buscarCalendario(mes, anio)) {
            if (!fila.getDia().equals(diaActual)) {
                diaActual = fila.getDia();
                eventosDelDia = new ArrayList<>();
                dias.add(new DiaCalendarioDTO(diaActual, eventosDelDia));
            }
            eventosDelDia.add(mapper.toCalendarioDTO(fila));
        }
        return dias;
    }

    public EventoDetalleDTO buscarPorId(Integer id) {

        Evento evento = buscarEvento(id);

        // RN-02: Estados: BORRADOR → PUBLICADO → FINALIZADO y BORRADOR | PUBLICADO → CANCELADO . Los estudiantes
        // solo ven eventos PUBLICADO y FINALIZADO .
        if (evento.getEstado() == EstadoEvento.BORRADOR || evento.getEstado() == EstadoEvento.CANCELADO) {
            throw new ElementoNoEncontrado("No existe el evento con id " + id);
        }

        return toDetalle(evento);
    }

    // Endpoint 4: siempre nace en BORRADOR
    @Transactional
    public EventoDetalleDTO crear(EventoCreateDTO dto, Integer idUsuario) {

        Usuario organizador = buscarUsuario(idUsuario);
        if (organizador.getRol() == RolUsuario.ESTUDIANTE) {
            throw new AccesoDenegado("Solo organizadores y administradores pueden crear eventos");
        }

        // Relaciones
        Lugar lugar = buscarLugar(dto.idLugar());
        Categoria categoria = buscarCategoria(dto.idCategoria());
        List<Curso> cursos = buscarCursos(dto.idCursos());

        Evento evento = mapper.toEntity(dto);
        evento.setLugar(lugar);
        evento.setCategoria(categoria);
        evento.setOrganizador(organizador);
        evento.setEstado(EstadoEvento.BORRADOR);
        evento.getCursos().addAll(cursos);

        comprobarFechasAforoYSolape(evento, 0);

        // El codigo EVT-xxx lleva el id, que no existe hasta guardar
        evento.setCodigo("TMP-" + UUID.randomUUID().toString().substring(0, 13));
        repository.save(evento);
        evento.setCodigo(String.format("EVT-%03d", evento.getId()));
        repository.save(evento);

        log.info("Evento creado: {} por el usuario {}", evento.getCodigo(), idUsuario);
        return toDetalle(evento);
    }


    // edicion parcial (RN-01 y RN-06)
    @Transactional
    public EventoDetalleDTO actualizar(Integer id, EditarEventoDTO dto, Integer idUsuario) {

        Evento evento = buscarEvento(id);
        Usuario autor = buscarUsuario(idUsuario);
        comprobarOrganizador(evento, autor);

        if (evento.getEstado() != EstadoEvento.BORRADOR && evento.getEstado() != EstadoEvento.PUBLICADO) {
            throw new ReglaNegocioException("No se puede editar un evento " + evento.getEstado());
        }

        // Valores de antes, para el historial
        String fechaInicioAntes = String.valueOf(evento.getFechaInicio());
        String horaInicioAntes = String.valueOf(evento.getHoraInicio());
        String fechaFinAntes = String.valueOf(evento.getFechaFin());
        String horaFinAntes = String.valueOf(evento.getHoraFin());
        String lugarAntes = evento.getLugar().getNombre();

        //Volcar los datos del dto en la entity (Ya existe)
        mapper.editarDatos(evento, dto);

        // Relaciones: solo si llegan en el dto
        if (dto.idLugar() != null) {
            evento.setLugar(buscarLugar(dto.idLugar()));
        }
        if (dto.idCategoria() != null) {
            evento.setCategoria(buscarCategoria(dto.idCategoria()));
        }

        comprobarFechasAforoYSolape(evento, evento.getId());

        if (dto.idCursos() != null) {
            cambiarCursos(evento, buscarCursos(dto.idCursos()));
        }

        repository.save(evento);

        // RN-06: en un evento publicado, los cambios de horario o de lugar se guardan y se avisan
        if (evento.getEstado() == EstadoEvento.PUBLICADO) {
            List<CambioEvento> cambios = new ArrayList<>();
            anotarCambio(cambios, evento, autor, "fechaInicio", fechaInicioAntes, String.valueOf(evento.getFechaInicio()));
            anotarCambio(cambios, evento, autor, "horaInicio", horaInicioAntes, String.valueOf(evento.getHoraInicio()));
            anotarCambio(cambios, evento, autor, "fechaFin", fechaFinAntes, String.valueOf(evento.getFechaFin()));
            anotarCambio(cambios, evento, autor, "horaFin", horaFinAntes, String.valueOf(evento.getHoraFin()));
            anotarCambio(cambios, evento, autor, "lugar", lugarAntes, evento.getLugar().getNombre());

            if (!cambios.isEmpty()) {
                cambioEventoRepository.saveAll(cambios);
                log.info("Evento {} modificado: {} cambios de horario o lugar", evento.getId(), cambios.size());
                notificacionService.notificar(TipoNotificacion.EVENTO_MODIFICADO,
                        "\"" + evento.getTitulo() + "\" ha cambiado: ahora es el " + evento.getFechaInicio()
                                + " a las " + evento.getHoraInicio() + " en " + evento.getLugar().getNombre() + ".",
                        TipoRecurso.EVENTO, evento.getId(), inscripcionRepository.findUsuariosInscritos(evento.getId()));
            }
        }

        return toDetalle(evento);
    }


    // Endpoint 6: RN-02, BORRADOR -> PUBLICADO y BORRADOR | PUBLICADO -> CANCELADO.
    // A FINALIZADO solo pasa la tarea programada.
    @Transactional
    public EventoDetalleDTO cambiarEstado(Integer id, EstadoEvento nuevoEstado, Integer idUsuario) {

        Evento evento = buscarEvento(id);
        comprobarOrganizador(evento, buscarUsuario(idUsuario));

        EstadoEvento actual = evento.getEstado();
        boolean permitido = false;
        if (nuevoEstado == EstadoEvento.PUBLICADO) {
            permitido = actual == EstadoEvento.BORRADOR;
        } else if (nuevoEstado == EstadoEvento.CANCELADO) {
            permitido = actual == EstadoEvento.BORRADOR || actual == EstadoEvento.PUBLICADO;
        }

        if (!permitido) {
            throw new ReglaNegocioException("No se puede pasar un evento de " + actual + " a " + nuevoEstado);
        }

        evento.setEstado(nuevoEstado);
        repository.save(evento);
        log.info("Evento {} pasa de {} a {}", evento.getId(), actual, nuevoEstado);

        if (nuevoEstado == EstadoEvento.CANCELADO) {
            notificacionService.notificar(TipoNotificacion.EVENTO_CANCELADO,
                    "\"" + evento.getTitulo() + "\" se ha cancelado.",
                    TipoRecurso.EVENTO, evento.getId(), inscripcionRepository.findUsuariosInscritos(evento.getId()));
        }

        return toDetalle(evento);
    }


    // Para la tarea programada (fase 5): Q4, un solo UPDATE en vez de cargar y guardar uno a uno
    @Transactional
    public int finalizarTerminados() {
        LocalDateTime ahora = LocalDateTime.now();
        int finalizados = repository.finalizarTerminados(ahora.toLocalDate(), ahora.toLocalTime());
        log.info("Eventos finalizados automáticamente: {}", finalizados);
        return finalizados;
    }

    private EventoDetalleDTO toDetalle(Evento evento) {
        List<InscripcionResumenDTO> inscritos = inscripcionRepository.contarPorTipoYEstado(evento.getId());

        long ocupadas = 0;
        for (InscripcionResumenDTO fila : inscritos) {
            if (fila.estado() == EstadoInscripcion.CONFIRMADA) {
                ocupadas = fila.total();
            }
        }
        int plazasLibres = (int) Math.max(0, aforoEfectivo(evento) - ocupadas);
        return mapper.toDetalleDTO(evento, plazasLibres, inscritos);
    }

    private void comprobarFechasAforoYSolape(Evento evento, Integer idExcluido) {

        LocalDateTime inicio = LocalDateTime.of(evento.getFechaInicio(), evento.getHoraInicio());
        LocalDateTime fin = LocalDateTime.of(evento.getFechaFin(), evento.getHoraFin());

        if (!fin.isAfter(inicio)) {
            throw new ReglaNegocioException("El fin tiene que ser posterior al inicio");
        }
        if (evento.getFechaLimite() != null && evento.getFechaLimite().isAfter(evento.getFechaInicio())) {
            throw new ReglaNegocioException("La fecha límite no puede ser posterior al inicio");
        }
        if (evento.getAforoMaximo() != null && evento.getAforoMaximo() > evento.getLugar().getAforoMaximo()) {
            throw new ReglaNegocioException("El aforo del evento (" + evento.getAforoMaximo()
                    + ") supera el del lugar (" + evento.getLugar().getAforoMaximo() + ")");
        }
        if (repository.existeSolape(evento.getLugar().getId(), inicio, fin, idExcluido)) {
            throw new ElementoDuplicado("Ya hay otro evento en " + evento.getLugar().getNombre() + " en ese horario");
        }
    }

    private int aforoEfectivo(Evento evento) {
        if (evento.getAforoMaximo() != null) {
            return evento.getAforoMaximo();
        }
        return evento.getLugar().getAforoMaximo();
    }

    private void comprobarOrganizador(Evento evento, Usuario usuario) {
        boolean esAdmin = usuario.getRol() == RolUsuario.ADMIN;
        boolean esSuyo = evento.getOrganizador().getId().equals(usuario.getId());
        if (!esAdmin && !esSuyo) {
            throw new AccesoDenegado("Solo el organizador del evento o un administrador puede hacer esto");
        }
    }

    private void cambiarCursos(Evento evento, List<Curso> cursos) {
        evento.getCursos().retainAll(cursos);
        evento.getCursos().addAll(cursos);
    }


    private void anotarCambio(List<CambioEvento> cambios, Evento evento, Usuario autor, String campo,
                              String antes, String despues) {
        if (!Objects.equals(antes, despues)) {
            CambioEvento cambio = new CambioEvento();
            cambio.setEvento(evento);
            cambio.setAutor(autor);
            cambio.setCampo(campo);
            cambio.setValorAnterior(antes);
            cambio.setValorNuevo(despues);
            cambios.add(cambio);
        }
    }


    private List<Curso> buscarCursos(List<Integer> ids) {

        List<Curso> cursos = new ArrayList<>();
        if (ids == null) {
            return cursos;
        }

        for (Integer idCurso : ids) {
            Curso curso = cursoRepository.findById(idCurso)
                    .orElseThrow(() -> new RelacionNoEncontrada("No existe el curso con id " + idCurso));
            if (!cursos.contains(curso)) {
                cursos.add(curso);
            }
        }
        return cursos;
    }

    private Evento buscarEvento(Integer id) {
        return repository.findDetalleById(id)
                .orElseThrow(() -> new ElementoNoEncontrado("No existe el evento con id " + id));
    }


    private Usuario buscarUsuario(Integer id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ElementoNoEncontrado("No existe el usuario con id " + id));
    }


    private Lugar buscarLugar(Integer id) {
        return lugarRepository.findById(id)
                .orElseThrow(() -> new RelacionNoEncontrada("No existe el lugar con id " + id));
    }


    private Categoria buscarCategoria(Integer id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RelacionNoEncontrada("No existe la categoría con id " + id));
    }

}
