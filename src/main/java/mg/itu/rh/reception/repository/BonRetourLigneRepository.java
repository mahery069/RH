package mg.itu.rh.reception.repository;

import mg.itu.rh.reception.model.BonRetourLigne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BonRetourLigneRepository extends JpaRepository<BonRetourLigne, Long> {

    List<BonRetourLigne> findByIdBonRetour(Long idBonRetour);

    List<BonRetourLigne> findByIdBcLigne(Long idBcLigne);
}