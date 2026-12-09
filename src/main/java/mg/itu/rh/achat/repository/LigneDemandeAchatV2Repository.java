package mg.itu.rh.achat.repository;

import mg.itu.rh.achat.model.LigneDemandeAchatV2;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LigneDemandeAchatV2Repository extends JpaRepository<LigneDemandeAchatV2, Long> {

    List<LigneDemandeAchatV2> findByIdDa(Long idDa);

    List<LigneDemandeAchatV2> findByDemandeAchatId(Long idDa);
}
