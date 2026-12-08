package mg.itu.rh.temps.repository;

import mg.itu.rh.temps.model.JetonQrUtilise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface JetonQrUtiliseRepository extends JpaRepository<JetonQrUtilise, String> {
    long deleteByDateUtilisationBefore(LocalDateTime date);
}
