package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.model.FactureClient;
import mg.itu.rh.finance.model.FactureClientLigne;
import mg.itu.rh.finance.model.FactureClient.StatutFactureClient;
import mg.itu.rh.finance.repository.FactureClientLigneRepository;
import mg.itu.rh.finance.repository.FactureClientRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class FactureClientService {

    private final FactureClientRepository factureRepo;
    private final FactureClientLigneRepository ligneRepo;
    private final SequenceNumerotationService sequenceService;
    private final JournalService journal;

    public FactureClient creer(FactureClient facture, List<FactureClientLigne> lignes) {
        // Vérifier que la facture n'est pas un doublon
        if (factureRepo.findByNumero(facture.getNumero()).isPresent()) {
            throw new RegleMetierException("Une facture avec ce numéro existe déjà");
        }

        // Calculer les totaux
        BigDecimal totalHt = lignes.stream()
                .map(FactureClientLigne::getMontantHt)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalTva = lignes.stream()
                .map(FactureClientLigne::getMontantTva)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalTtc = lignes.stream()
                .map(FactureClientLigne::getMontantTtc)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        facture.setMontantHt(totalHt);
        facture.setMontantTva(totalTva);
        facture.setMontantTtc(totalTtc);
        facture.setMontantPaye(BigDecimal.ZERO);
        facture.setResteAPayer(totalTtc);
        facture.setStatut(StatutFactureClient.SAISIE);

        if (facture.getNumero() == null || facture.getNumero().isEmpty()) {
            facture.setNumero(sequenceService.genererNumero("FC"));
        }

        facture = factureRepo.save(facture);

        // Sauvegarder les lignes
        for (FactureClientLigne ligne : lignes) {
            ligne.setIdFactureClient(facture.getId());
            ligneRepo.save(ligne);
        }

        journal.enregistrer("facture_client", facture.getId(), "CREATION_FACTURE_CLIENT", null, null, "Facture client " + facture.getNumero() + " créée");

        return facture;
    }

    public FactureClient valider(Long id) {
        FactureClient facture = factureRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable"));

        if (facture.getStatut() != StatutFactureClient.SAISIE) {
            throw new RegleMetierException("Seule une facture en statut SAISIE peut être validée");
        }

        facture.setStatut(StatutFactureClient.EMISE);
        facture = factureRepo.save(facture);

        journal.enregistrer("facture_client", facture.getId(), "VALIDATION_FACTURE_CLIENT", null, null, "Facture client " + facture.getNumero() + " validée");

        return facture;
    }

    public FactureClient annuler(Long id, String motif) {
        FactureClient facture = factureRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable"));

        if (facture.getStatut() == StatutFactureClient.SOLDEE) {
            throw new RegleMetierException("Impossible d'annuler une facture soldée");
        }

        facture.setStatut(StatutFactureClient.ANNULEE);
        facture.setMotifBlocage(motif);
        facture = factureRepo.save(facture);

        journal.enregistrer("facture_client", facture.getId(), "ANNULATION_FACTURE_CLIENT", null, null, "Facture client " + facture.getNumero() + " annulée");

        return facture;
    }

    @Transactional(readOnly = true)
    public List<FactureClient> lister() {
        return factureRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<FactureClient> listerParClient(Long idClient) {
        return factureRepo.findByIdClient(idClient);
    }

    @Transactional(readOnly = true)
    public FactureClient trouver(Long id) {
        return factureRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Facture introuvable"));
    }

    @Transactional(readOnly = true)
    public List<FactureClientLigne> getLignes(Long idFacture) {
        return ligneRepo.findByIdFactureClient(idFacture);
    }
}
