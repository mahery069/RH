package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.LigneDemandeAchat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LigneDemandeAchatRepository extends JpaRepository<LigneDemandeAchat, Long> {
    List<LigneDemandeAchat> findByDemandeId(Long demandeId);
}
