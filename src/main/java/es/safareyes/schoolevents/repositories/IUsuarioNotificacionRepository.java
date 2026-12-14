package es.safareyes.schoolevents.repositories;

import es.safareyes.schoolevents.entities.UsuarioNotificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IUsuarioNotificacionRepository extends JpaRepository<UsuarioNotificacion, Integer> {
    Page<UsuarioNotificacion> findByUsuario_Id(Integer usuarioId, Pageable pageable);
    long countByUsuario_Id(Integer usuarioId);


}
