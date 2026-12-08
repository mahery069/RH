package mg.itu.rh.socle.repository;

import mg.itu.rh.socle.model.JournalMouvement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface JournalMouvementRepository
        extends JpaRepository<JournalMouvement, Long>, JpaSpecificationExecutor<JournalMouvement> {
}