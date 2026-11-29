package es.safareyes.schoolevents.especificaciones;

import es.safareyes.schoolevents.entities.Curso;
import es.safareyes.schoolevents.entities.EstadoEvento;
import es.safareyes.schoolevents.entities.Evento;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.List;

public class EventoSpecificaciones {

    private EventoSpecificaciones() {
    }

    // para que el público solo ve eventos publicados y finalizados
    public static Specification<Evento> visibles() {
        return (root, query, cb) -> root.get("estado").in(List.of(EstadoEvento.PUBLICADO, EstadoEvento.FINALIZADO));
    }

    public static Specification<Evento> deCategoria(Integer idCategoria) {
        return (root, query, cb) -> cb.equal(root.get("categoria").get("id"), idCategoria);
    }

    // Busca el texto en el título o en la descripción, sin distinguir mayúsculas
    public static Specification<Evento> conTexto(String texto) {
        String patron = "%" + texto.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("titulo")), patron),
                cb.like(cb.lower(root.get("descripcion")), patron));
    }

    public static Specification<Evento> desde(LocalDate desde) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fechaInicio"), desde);
    }

    public static Specification<Evento> hasta(LocalDate hasta) {
        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("fechaInicio"), hasta);
    }

    public static Specification<Evento> paraCurso(Integer idCurso) {
        return (root, query, cb) -> {
            // Subconsulta sobre el mismo evento: ¿alguno de sus cursos es el pedido?
            Subquery<Integer> deEseCurso = query.subquery(Integer.class);
            Root<Evento> mismoEvento = deEseCurso.correlate(root);
            Join<Evento, Curso> curso = mismoEvento.join("cursos");
            deEseCurso.select(curso.get("id")).where(cb.equal(curso.get("id"), idCurso));

            // cursos IS EMPTY  OR  EXISTS (curso pedido)
            return cb.or(cb.isEmpty(root.get("cursos")), cb.exists(deEseCurso));
        };
    }
}
