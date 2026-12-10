package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.LigneBonReception;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LigneBonReceptionRepository extends JpaRepository<LigneBonReception, Long> {
    List<LigneBonReception> findByBonReceptionId(Long bonReceptionId);
}
