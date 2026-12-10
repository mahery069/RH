package mg.itu.rh.finance.repository;

import mg.itu.rh.finance.model.Encaissement;
import mg.itu.rh.finance.model.Encaissement.StatutEncaissement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EncaissementRepository extends JpaRepository<Encaissement, Long> {

    Optional<Encaissement> findByNumero(String numero);

    List<Encaissement> findByIdClient(Long idClient);

    List<Encaissement> findByStatut(StatutEncaissement statut);
}
