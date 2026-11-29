package es.safareyes.schoolevents.repositories;

import es.safareyes.schoolevents.entities.Evento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface IEventoRepository extends JpaRepository<Evento, Integer>, JpaSpecificationExecutor<Evento> {

    @Override
    @EntityGraph(attributePaths = {"lugar", "categoria"})
    Page<Evento> findAll(Specification<Evento> spec, Pageable pageable);


    @EntityGraph(attributePaths = {"lugar", "categoria", "organizador", "cursos"})
    Optional<Evento> findDetalleById(Integer id);

    @Query(nativeQuery = true, value = """
            SELECT CAST(DATE_TRUNC('day', e.fecha_inicio + e.hora_inicio) AS date) AS "dia",
                   e.id           AS "id",
                   e.titulo       AS "titulo",
                   e.hora_inicio  AS "horaInicio",
                   e.hora_fin     AS "horaFin",
                   l.nombre       AS "lugar",
                   c.nombre       AS "categoria",
                   c.icono        AS "icono",
                   c.color        AS "color"
            FROM evento e
                JOIN lugar l ON l.id = e.id_lugar
                JOIN categoria c ON c.id = e.id_categoria
            WHERE e.estado IN ('PUBLICADO', 'FINALIZADO')
              AND e.fecha_inicio >= MAKE_DATE(:anio, :mes, 1)
              AND e.fecha_inicio <  MAKE_DATE(:anio, :mes, 1) + INTERVAL '1 month'
            ORDER BY "dia", e.hora_inicio
            """)
    List<EventoCalendarioView> buscarCalendario(@Param("mes") Integer mes, @Param("anio") Integer anio);

    @Query(nativeQuery = true, value = """
            SELECT EXISTS (
                SELECT 1 FROM evento e
                WHERE e.id_lugar = :idLugar
                  AND e.estado <> 'CANCELADO'
                  AND e.id <> :idExcluido
                  AND (e.fecha_inicio + e.hora_inicio) < :fin
                  AND (e.fecha_fin + e.hora_fin) > :inicio)
            """)
    boolean existeSolape(@Param("idLugar") Integer idLugar,
                         @Param("inicio") LocalDateTime inicio,
                         @Param("fin") LocalDateTime fin,
                         @Param("idExcluido") Integer idExcluido);

    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE Evento e SET e.estado = es.safareyes.schoolevents.entities.EstadoEvento.FINALIZADO
            WHERE e.estado = es.safareyes.schoolevents.entities.EstadoEvento.PUBLICADO
              AND (e.fechaFin < :hoy OR (e.fechaFin = :hoy AND e.horaFin <= :ahora))
            """)
    int finalizarTerminados(@Param("hoy") LocalDate hoy, @Param("ahora") LocalTime ahora);

}
