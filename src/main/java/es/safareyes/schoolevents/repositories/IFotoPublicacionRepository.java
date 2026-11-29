package es.safareyes.schoolevents.repositories;

import es.safareyes.schoolevents.entities.FotoPublicacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public interface IFotoPublicacionRepository extends JpaRepository<FotoPublicacion, Integer> {

}
