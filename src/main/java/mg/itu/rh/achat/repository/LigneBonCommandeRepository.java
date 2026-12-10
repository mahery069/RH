package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.LigneBonCommande;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LigneBonCommandeRepository extends JpaRepository<LigneBonCommande, Long> {
    List<LigneBonCommande> findByBonCommandeId(Long bonCommandeId);
}
