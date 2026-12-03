package es.safareyes.schoolevents.repositories;

import es.safareyes.schoolevents.entities.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IUsuarioRepository extends JpaRepository<Usuario, Integer> {
        Optional<Usuario> findByEmailIgnoreCase(String email);
        boolean existsByEmailIgnoreCase(String email);
}
