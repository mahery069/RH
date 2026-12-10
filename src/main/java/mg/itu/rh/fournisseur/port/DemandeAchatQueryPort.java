package mg.itu.rh.fournisseur.port;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface DemandeAchatQueryPort {

    Optional<DaApprouvee> trouverApprouvee(Long idDa);

    List<DaApprouvee> listerApprouvees();

    record DaApprouvee(Long id, String reference, Long idCentreCout, List<LigneDa> lignes) {}

    record LigneDa(Long idLigne, Long idArticle, String designation, BigDecimal quantite) {}
}
