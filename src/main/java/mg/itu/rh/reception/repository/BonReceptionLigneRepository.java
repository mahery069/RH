package mg.itu.rh.reception.repository;

import mg.itu.rh.reception.model.BonReceptionLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BonReceptionLigneRepository extends JpaRepository<BonReceptionLigne, Long> {

    List<BonReceptionLigne> findByIdBr(Long idBr);

    List<BonReceptionLigne> findByIdBcLigne(Long idBcLigne);
}