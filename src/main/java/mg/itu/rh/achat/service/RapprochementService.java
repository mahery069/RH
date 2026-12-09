package mg.itu.rh.achat.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.achat.model.BonCommande;
import mg.itu.rh.achat.model.BonReception;
import mg.itu.rh.achat.model.Facture;
import mg.itu.rh.achat.repository.BonCommandeRepository;
import mg.itu.rh.achat.repository.BonReceptionRepository;
import mg.itu.rh.achat.repository.FactureRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RapprochementService {

    private final BonCommandeRepository bcRepo;
    private final BonReceptionRepository brRepo;
    @Qualifier("factureAchatRepository")
    private final FactureRepository factureRepo;

    public Map<String, Object> rapprocherBC(Long idBC) {
        BonCommande bc = bcRepo.findById(idBC)
                .orElseThrow(() -> new IllegalArgumentException("Bon de commande non trouvé"));

        Map<String, Object> resultat = new HashMap<>();
        resultat.put("referenceBC", bc.getReference());
        resultat.put("montantBC", bc.getMontantTotal());

        // Récupérer les BR associés
        var brs = brRepo.findByBonCommandeId(idBC);
        BigDecimal totalBR = brs.stream()
                .filter(br -> br.getStatut() == mg.itu.rh.achat.model.StatutReception.RECEPTION_COMPLETE || 
                              br.getStatut() == mg.itu.rh.achat.model.StatutReception.RECEPTION_PARTIELLE)
                .map(br -> br.getBonCommande() != null ? br.getBonCommande().getMontantTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        resultat.put("nombreBR", brs.size());
        resultat.put("totalBR", totalBR);
        resultat.put("ecartMontantBR", bc.getMontantTotal().subtract(totalBR));

        // Récupérer les factures associées
        var factures = factureRepo.findByBonCommandeId(idBC);
        BigDecimal totalFactures = factures.stream()
                .filter(f -> f.getStatut() == mg.itu.rh.achat.model.StatutFacture.VALIDEE || 
                              f.getStatut() == mg.itu.rh.achat.model.StatutFacture.PAYEE)
                .map(Facture::getMontantTTC)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        resultat.put("nombreFactures", factures.size());
        resultat.put("totalFactures", totalFactures);
        resultat.put("ecartMontantFacture", bc.getMontantTotal().subtract(totalFactures));

        // Vérifier la cohérence
        boolean coherent = totalBR.compareTo(totalFactures) == 0 && 
                          totalBR.compareTo(bc.getMontantTotal()) == 0;
        resultat.put("coherent", coherent);

        return resultat;
    }

    public Map<String, Object> rapprocherBR(Long idBR) {
        BonReception br = brRepo.findById(idBR)
                .orElseThrow(() -> new IllegalArgumentException("Bon de réception non trouvé"));

        Map<String, Object> resultat = new HashMap<>();
        resultat.put("referenceBR", br.getReference());

        BonCommande bc = br.getBonCommande();
        if (bc != null) {
            resultat.put("referenceBC", bc.getReference());
            resultat.put("montantBC", bc.getMontantTotal());
        }

        // Récupérer les factures associées
        var factures = factureRepo.findByBonReceptionId(idBR);
        BigDecimal totalFactures = factures.stream()
                .filter(f -> f.getStatut() == mg.itu.rh.achat.model.StatutFacture.VALIDEE || 
                              f.getStatut() == mg.itu.rh.achat.model.StatutFacture.PAYEE)
                .map(Facture::getMontantTTC)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        resultat.put("nombreFactures", factures.size());
        resultat.put("totalFactures", totalFactures);

        if (bc != null) {
            resultat.put("ecartMontant", bc.getMontantTotal().subtract(totalFactures));
        }

        return resultat;
    }

    public Map<String, Object> rapprocherFacture(Long idFacture) {
        Facture facture = factureRepo.findById(idFacture)
                .orElseThrow(() -> new IllegalArgumentException("Facture non trouvée"));

        Map<String, Object> resultat = new HashMap<>();
        resultat.put("referenceFacture", facture.getReference());
        resultat.put("montantFacture", facture.getMontantTTC());

        BonReception br = facture.getBonReception();
        if (br != null) {
            resultat.put("referenceBR", br.getReference());
            BonCommande bc = br.getBonCommande();
            if (bc != null) {
                resultat.put("referenceBC", bc.getReference());
                resultat.put("montantBC", bc.getMontantTotal());
                resultat.put("ecartMontant", bc.getMontantTotal().subtract(facture.getMontantTTC()));
            }
        }

        return resultat;
    }
}
