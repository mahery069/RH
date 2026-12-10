package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.dto.AvoirForm;
import mg.itu.rh.finance.model.AvoirFournisseur;
import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.model.StatutFacture;
import mg.itu.rh.finance.repository.AvoirFournisseurRepository;
import mg.itu.rh.finance.repository.FactureRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AvoirFournisseurService {

    private final AvoirFournisseurRepository avoirRepo;
    private final FactureRepository factureRepo;
    private final SequenceNumerotationService sequenceService;
    private final JournalService journal;

    public AvoirFournisseur creer(AvoirForm form) {
        // Vérifier que l'avoir n'est pas un doublon
        if (avoirRepo.findByNumero(form.getNumero()).isPresent()) {
            throw new RegleMetierException("Un avoir avec ce numéro existe déjà");
        }

        // Calculer TVA et TTC
        BigDecimal montantTva = form.getMontantHt()
                .multiply(form.getTauxTva())
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal montantTtc = form.getMontantHt().add(montantTva);

        AvoirFournisseur avoir = AvoirFournisseur.builder()
                .numero(form.getNumero() != null ? form.getNumero() : sequenceService.genererNumero("AV"))
                .idFournisseur(form.getIdFournisseur())
                .idBonRetour(form.getIdBonRetour())
                .idReclamation(form.getIdReclamation())
                .montantHt(form.getMontantHt())
                .tauxTva(form.getTauxTva())
                .montantTva(montantTva)
                .montantTtc(montantTtc)
                .motif(form.getMotif())
                .statut(AvoirFournisseur.StatutAvoir.SAISIE)
                .build();

        avoir = avoirRepo.save(avoir);
        
        journal.enregistrer("avoir_fournisseur", avoir.getId(), "CREATION_AVOIR", null, null, "Avoir fournisseur " + avoir.getNumero() + " créé");
        
        return avoir;
    }

    public AvoirFournisseur imputerSurFacture(Long idAvoir, Long idFacture) {
        AvoirFournisseur avoir = avoirRepo.findById(idAvoir)
                .orElseThrow(() -> new RegleMetierException("Avoir introuvable"));
        
        Facture facture = factureRepo.findById(idFacture)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable"));

        if (avoir.getStatut() != AvoirFournisseur.StatutAvoir.SAISIE) {
            throw new RegleMetierException("Cet avoir a déjà été imputé ou annulé");
        }

        if (facture.getStatut() == StatutFacture.PAYEE) {
            throw new RegleMetierException("Impossible d'imputer un avoir sur une facture soldée");
        }

        // Imputer l'avoir sur la facture
        avoir.setIdFactureImputee(idFacture);
        avoir.setStatut(AvoirFournisseur.StatutAvoir.IMPUTE);
        avoir = avoirRepo.save(avoir);

        // Réduire le montant payé de la facture (l'avoir réduit ce qui est dû)
        BigDecimal nouveauPaye = facture.getMontantPaye().subtract(avoir.getMontantTtc());
        if (nouveauPaye.compareTo(BigDecimal.ZERO) < 0) {
            nouveauPaye = BigDecimal.ZERO;
        }
        facture.setMontantPaye(nouveauPaye);
        
        // Mettre à jour le statut de la facture si soldée
        if (facture.getResteAPayer().compareTo(BigDecimal.ZERO) == 0) {
            facture.setStatut(StatutFacture.PAYEE);
        }
        
        factureRepo.save(facture);

        journal.enregistrer("avoir_fournisseur", avoir.getId(), "IMPUTATION_AVOIR", null, null, "Avoir " + avoir.getNumero() + " imputé sur facture " + facture.getReference());

        return avoir;
    }

    public AvoirFournisseur annuler(Long idAvoir, String motif) {
        AvoirFournisseur avoir = avoirRepo.findById(idAvoir)
                .orElseThrow(() -> new RegleMetierException("Avoir introuvable"));

        if (avoir.getStatut() == AvoirFournisseur.StatutAvoir.ANNULE) {
            throw new RegleMetierException("Cet avoir est déjà annulé");
        }

        if (avoir.getStatut() == AvoirFournisseur.StatutAvoir.IMPUTE) {
            throw new RegleMetierException("Impossible d'annuler un avoir déjà imputé");
        }

        avoir.setStatut(AvoirFournisseur.StatutAvoir.ANNULE);
        avoir.setMotif(motif);
        avoir = avoirRepo.save(avoir);

        journal.enregistrer("avoir_fournisseur", avoir.getId(), "ANNULATION_AVOIR", null, null, "Avoir " + avoir.getNumero() + " annulé");

        return avoir;
    }

    @Transactional(readOnly = true)
    public List<AvoirFournisseur> lister() {
        return avoirRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<AvoirFournisseur> listerParFournisseur(Long idFournisseur) {
        return avoirRepo.findByIdFournisseur(idFournisseur);
    }

    @Transactional(readOnly = true)
    public List<AvoirFournisseur> listerAvoirsNonImputes() {
        return avoirRepo.findAvoirsNonImputes();
    }

    @Transactional(readOnly = true)
    public AvoirFournisseur trouver(Long id) {
        return avoirRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Avoir introuvable"));
    }
}
