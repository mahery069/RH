package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.dto.PaiementForm;
import mg.itu.rh.finance.model.Facture;
import mg.itu.rh.finance.model.Paiement;
import mg.itu.rh.finance.model.StatutFacture;
import mg.itu.rh.finance.model.StatutPaiement;
import mg.itu.rh.finance.repository.FactureRepository;
import mg.itu.rh.finance.repository.PaiementRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional
public class PaiementFinanceService {

    private final PaiementRepository paiementRepo;
    @Qualifier("factureFinanceRepository")
    private final FactureRepository factureRepo;
    private final SequenceNumerotationService sequenceService;
    private final JournalService journal;

    public Paiement enregistrer(PaiementForm form) {
        Facture facture = factureRepo.findById(form.getIdFacture())
                .orElseThrow(() -> new RegleMetierException("Facture introuvable"));

        // Règle métier : uniquement facture VALIDEE (ou déjà partiellement payée)
        if (facture.getStatut() != StatutFacture.VALIDEE
                && facture.getStatut() != StatutFacture.PARTIELLEMENT_PAYEE) {
            throw new RegleMetierException(
                    "Paiement impossible : la facture doit être VALIDEE (statut actuel : "
                            + facture.getStatut() + "). "
                            + "Rappel : facture sans réception = non payable.");
        }

        if (facture.getStatut() == StatutFacture.PAYEE) {
            throw new RegleMetierException("Facture déjà soldée");
        }

        BigDecimal reste = facture.getResteAPayer();
        if (form.getMontant().compareTo(reste) > 0) {
            throw new RegleMetierException(
                    "Montant (" + form.getMontant() + ") > reste à payer (" + reste + ")");
        }

        Paiement p = new Paiement();
        p.setReference(sequenceService.genererNumero("PAY"));
        p.setStatut(StatutPaiement.EFFECTUE);
        p.setFacture(facture);
        p.setMontant(form.getMontant());
        p.setDatePaiement(form.getDatePaiement());
        p.setModePaiement(form.getModePaiement());
        p.setReferenceBancaire(form.getReferenceBancaire());
        p.setCommentaire(form.getCommentaire());
        paiementRepo.save(p);

        // Maj montant payé + statut
        BigDecimal nouveauPaye = (facture.getMontantPaye() != null ? facture.getMontantPaye() : BigDecimal.ZERO)
                .add(form.getMontant());
        facture.setMontantPaye(nouveauPaye);
        if (nouveauPaye.compareTo(facture.getMontantTtc()) >= 0) {
            facture.setStatut(StatutFacture.PAYEE);
        } else {
            facture.setStatut(StatutFacture.PARTIELLEMENT_PAYEE);
        }
        factureRepo.save(facture);

        // Ajouter à la collection si mapping bidirectionnel
        if (facture.getPaiements() != null) {
            facture.getPaiements().add(p);
        }

        journal.enregistrer("PAIEMENT", p.getId(), "CREATION",
                null, p.getReference(), "facture=" + facture.getReference() + " montant=" + p.getMontant());
        return p;
    }
}
