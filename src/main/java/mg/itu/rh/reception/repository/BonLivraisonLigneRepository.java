package mg.itu.rh.reception.repository;

import mg.itu.rh.reception.model.BonLivraisonLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BonLivraisonLigneRepository extends JpaRepository<BonLivraisonLigne, Long> {

    List<BonLivraisonLigne> findByIdBl(Long idBl);

    List<BonLivraisonLigne> findByIdBcLigne(Long idBcLigne);
}