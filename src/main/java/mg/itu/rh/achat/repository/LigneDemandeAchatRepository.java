package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.LigneDemandeAchat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LigneDemandeAchatRepository extends JpaRepository<LigneDemandeAchat, Long> {
    @Query("SELECT l FROM LigneDemandeAchat l WHERE l.demandeAchat.id = :demandeId")
    List<LigneDemandeAchat> findByDemandeId(@Param("demandeId") Long demandeId);
}
