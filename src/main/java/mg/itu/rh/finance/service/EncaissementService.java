package mg.itu.rh.finance.service;

import lombok.RequiredArgsConstructor;
import mg.itu.rh.commun.RegleMetierException;
import mg.itu.rh.finance.model.Encaissement;
import mg.itu.rh.finance.model.EncaissementAffectation;
import mg.itu.rh.finance.model.Encaissement.StatutEncaissement;
import mg.itu.rh.finance.model.FactureClient;
import mg.itu.rh.finance.model.FactureClient.StatutFactureClient;
import mg.itu.rh.finance.repository.EncaissementAffectationRepository;
import mg.itu.rh.finance.repository.EncaissementRepository;
import mg.itu.rh.finance.repository.FactureClientRepository;
import mg.itu.rh.socle.JournalService;
import mg.itu.rh.socle.service.SequenceNumerotationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class EncaissementService {

    private final EncaissementRepository encaissementRepo;
    private final EncaissementAffectationRepository affectationRepo;
    private final FactureClientRepository factureRepo;
    private final SequenceNumerotationService sequenceService;
    private final JournalService journal;

    public Encaissement creer(Encaissement encaissement, List<Long> idsFactures, List<BigDecimal> montants) {
        // Vérifier que l'encaissement n'est pas un doublon
        if (encaissementRepo.findByNumero(encaissement.getNumero()).isPresent()) {
            throw new RegleMetierException("Un encaissement avec ce numéro existe déjà");
        }

        if (encaissement.getNumero() == null || encaissement.getNumero().isEmpty()) {
            encaissement.setNumero(sequenceService.genererNumero("ENC"));
        }

        encaissement.setStatut(StatutEncaissement.SAISIE);
        encaissement = encaissementRepo.save(encaissement);

        // Affecter aux factures
        if (idsFactures != null && !idsFactures.isEmpty()) {
            BigDecimal totalAffecte = BigDecimal.ZERO;
            for (int i = 0; i < idsFactures.size(); i++) {
                Long idFacture = idsFactures.get(i);
                BigDecimal montant = montants.get(i);
                
                FactureClient facture = factureRepo.findById(idFacture)
                        .orElseThrow(() -> new RegleMetierException("Facture introuvable"));

                if (facture.getStatut() != StatutFactureClient.EMISE && 
                    facture.getStatut() != StatutFactureClient.PARTIELLEMENT_PAYEE) {
                    throw new RegleMetierException("La facture n'est pas en statut payable");
                }

                // Créer l'affectation
                EncaissementAffectation affectation = EncaissementAffectation.builder()
                        .idEncaissement(encaissement.getId())
                        .idFactureClient(idFacture)
                        .montantAffecte(montant)
                        .build();
                affectationRepo.save(affectation);

                // Mettre à jour la facture
                BigDecimal nouveauPaye = facture.getMontantPaye().add(montant);
                BigDecimal nouveauReste = facture.getResteAPayer().subtract(montant);
                
                if (nouveauReste.compareTo(BigDecimal.ZERO) < 0) {
                    nouveauReste = BigDecimal.ZERO;
                }

                facture.setMontantPaye(nouveauPaye);
                facture.setResteAPayer(nouveauReste);

                if (nouveauReste.compareTo(BigDecimal.ZERO) == 0) {
                    facture.setStatut(StatutFactureClient.SOLDEE);
                } else {
                    facture.setStatut(StatutFactureClient.PARTIELLEMENT_PAYEE);
                }

                factureRepo.save(facture);
                totalAffecte = totalAffecte.add(montant);
            }

            // Vérifier que le total affecté ne dépasse pas le montant de l'encaissement
            if (totalAffecte.compareTo(encaissement.getMontant()) > 0) {
                throw new RegleMetierException("Le total affecté dépasse le montant de l'encaissement");
            }
        }

        journal.enregistrer("encaissement", encaissement.getId(), "CREATION_ENCAISSEMENT", null, null, "Encaissement " + encaissement.getNumero() + " créé");

        return encaissement;
    }

    public Encaissement valider(Long id) {
        Encaissement encaissement = encaissementRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Encaissement introuvable"));

        encaissement.setStatut(StatutEncaissement.VALIDE);
        encaissement = encaissementRepo.save(encaissement);

        journal.enregistrer("encaissement", encaissement.getId(), "VALIDATION_ENCAISSEMENT", null, null, "Encaissement " + encaissement.getNumero() + " validé");

        return encaissement;
    }

    @Transactional(readOnly = true)
    public List<Encaissement> lister() {
        return encaissementRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<Encaissement> listerParClient(Long idClient) {
        return encaissementRepo.findByIdClient(idClient);
    }

    @Transactional(readOnly = true)
    public Encaissement trouver(Long id) {
        return encaissementRepo.findById(id)
                .orElseThrow(() -> new RegleMetierException("Encaissement introuvable"));
    }

    @Transactional(readOnly = true)
    public List<EncaissementAffectation> getAffectations(Long idEncaissement) {
        return affectationRepo.findByIdEncaissement(idEncaissement);
    }
}
