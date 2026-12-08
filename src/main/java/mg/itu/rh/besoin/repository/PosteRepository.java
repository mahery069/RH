package mg.itu.rh.besoin.repository;

import mg.itu.rh.besoin.model.Poste;
import mg.itu.rh.besoin.model.StatutPoste;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PosteRepository extends JpaRepository<Poste, Long>, JpaSpecificationExecutor<Poste> {

    List<Poste> findByStatutOrderByIntituleAsc(StatutPoste statut);

    @Query(value = "select nextval('seq_poste_code')", nativeQuery = true)
    long prochainNumeroCode();
}
