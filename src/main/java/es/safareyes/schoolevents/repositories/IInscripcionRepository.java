package es.safareyes.schoolevents.repositories;

import es.safareyes.schoolevents.dtos.InscripcionResumenDTO;
import es.safareyes.schoolevents.dtos.ParticipacionDTO;
import es.safareyes.schoolevents.entities.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface IInscripcionRepository extends JpaRepository<Inscripcion, Integer> {

    // Page en vez de List :)
    @Query(value = """
            SELECT i FROM Inscripcion i
                JOIN FETCH i.usuario
                JOIN FETCH i.evento
            WHERE i.evento.id = :eventoId
            """,
            countQuery = """
            SELECT COUNT(i) FROM Inscripcion i
            WHERE i.evento.id = :eventoId
            """)
    Page<Inscripcion> buscarInscritosEvento(@Param("eventoId") Integer eventoId, Pageable pageable);

    // Una inscripción por persona y por evento (RN-04)
    Optional<Inscripcion> findByUsuarioIdAndEventoId(Integer usuarioId, Integer eventoId);

    // Para las plazas ocupadas y plazas libres
    long countByEventoIdAndEstado(Integer eventoId, EstadoInscripcion estado);

    // Lista de espera
    Optional<Inscripcion> findFirstByEventoIdAndEstadoOrderByPosicionEsperaAsc(Integer eventoId,
                                                                               EstadoInscripcion estado);
    // El último de la lista de espera
    Optional<Inscripcion> findTopByEventoIdAndEstadoOrderByPosicionEsperaDesc(Integer eventoId,
                                                                              EstadoInscripcion estado);
    // Detrás de un puesto en la lista de espera
    List<Inscripcion> findByEventoIdAndEstadoAndPosicionEsperaGreaterThan(Integer eventoId,
                                                                          EstadoInscripcion estado,
                                                                          Integer posicion);

    // Solo pueden publicar los estudiantes con asistencia confirmada.
    boolean existsByUsuarioIdAndEventoIdAndAsistioTrue(Integer usuarioId, Integer eventoId);

    // Plazas confirmadas de eventos publicados que empiezan entre dos días y que aún no tienen el recordatirio de 24 horas
    @EntityGraph(attributePaths = {"evento", "usuario"})
    List<Inscripcion> findByEstadoAndRecordatorio24hEnviadoFalseAndEventoEstadoAndEventoFechaInicioBetween(
            EstadoInscripcion estado, EstadoEvento estadoEvento, LocalDate desde, LocalDate hasta);

    // Lo mismo de arriba pero para el recordatorio de 1h ora
    @EntityGraph(attributePaths = {"evento", "usuario"})
    List<Inscripcion> findByEstadoAndRecordatorio1hEnviadoFalseAndEventoEstadoAndEventoFechaInicioBetween(
            EstadoInscripcion estado, EstadoEvento estadoEvento, LocalDate desde, LocalDate hasta);

    // Cuántos inscritos tiene un evento de cada tipo y estado?
    @Query("""
            SELECT new es.safareyes.schoolevents.dtos.InscripcionResumenDTO(i.tipo, i.estado, COUNT(i))
            FROM Inscripcion i
            WHERE i.evento.id = :eventoId
            GROUP BY i.tipo, i.estado
            ORDER BY i.tipo, i.estado
            """)
    List<InscripcionResumenDTO> contarPorTipoYEstado(@Param("eventoId") Integer eventoId);

    // Agenda que su evento, el lugar y la categoría en una única consulta
    @Query("""
            SELECT i FROM Inscripcion i
                JOIN FETCH i.evento e
                JOIN FETCH e.lugar
                JOIN FETCH e.categoria
            WHERE i.usuario.id = :usuarioId
              AND (:tipo IS NULL OR i.tipo = :tipo)
            ORDER BY e.fechaInicio, e.horaInicio
            """)
    List<Inscripcion> findAgenda(@Param("usuarioId") Integer usuarioId, @Param("tipo") TipoInscripcion tipo);

    // Para avisar a los inscritos de los cambios que se hayan hecho a un evento
    @Query("SELECT i.usuario FROM Inscripcion i WHERE i.evento.id = :eventoId")
    List<Usuario> findUsuariosInscritos(@Param("eventoId") Integer eventoId);

    // Informe de la participación (usando la función de COALESCE)
    @Query(nativeQuery = true, value = """
            SELECT c.nombre AS categoria,
                   COALESCE(cu.nombre, 'Sin curso') AS curso,
                   COUNT(i.*) AS asistentes
            FROM inscripcion i
                JOIN evento e ON e.id = i.id_evento
                JOIN categoria c ON c.id = e.id_categoria
                JOIN usuario u ON u.id = i.id_usuario
                LEFT JOIN curso cu ON cu.id = u.id_curso
            WHERE i.asistio = true
              AND e.estado = 'FINALIZADO'
              AND e.fecha_inicio BETWEEN :desde AND :hasta
            GROUP BY c.nombre, COALESCE(cu.nombre, 'Sin curso')
            ORDER BY c.nombre, curso
            """)
    List<ParticipacionDTO> informeParticipacion(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}