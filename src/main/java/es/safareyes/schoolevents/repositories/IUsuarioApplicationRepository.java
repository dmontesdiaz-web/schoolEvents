package es.safareyes.schoolevents.repositories;

import es.safareyes.schoolevents.entities.UsuarioApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IUsuarioApplicationRepository extends JpaRepository<UsuarioApplication, Integer> {

    UsuarioApplication findUsuarioApplicationByUsernameEqualsIgnoreCase(String username);
}
